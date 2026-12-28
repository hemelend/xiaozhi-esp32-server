package xiaozhi.modules.knowledge.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import xiaozhi.common.exception.ErrorCode;
import org.springframework.util.CollectionUtils;
import xiaozhi.common.exception.RenException;
import xiaozhi.modules.knowledge.dto.KnowledgeBaseDTO;
import xiaozhi.modules.knowledge.dto.KnowledgeFilesDTO;
import xiaozhi.modules.knowledge.dto.document.ChunkDTO;
import xiaozhi.modules.knowledge.dto.document.RetrievalDTO;
import xiaozhi.modules.knowledge.dto.document.DocumentDTO;
import xiaozhi.common.page.PageData;
import xiaozhi.common.redis.RedisKeys;
import xiaozhi.common.redis.RedisUtils;
import xiaozhi.common.service.impl.BaseServiceImpl;
import xiaozhi.modules.knowledge.dao.DocumentDao;
import xiaozhi.modules.knowledge.entity.DocumentEntity;
import xiaozhi.modules.knowledge.rag.KnowledgeBaseAdapter;
import xiaozhi.modules.knowledge.rag.KnowledgeBaseAdapterFactory;
import xiaozhi.modules.knowledge.service.KnowledgeBaseService;
import xiaozhi.modules.knowledge.service.KnowledgeFilesService;
import xiaozhi.modules.security.user.SecurityUser;

@Service
@Slf4j
public class KnowledgeFilesServiceImpl extends BaseServiceImpl<DocumentDao, DocumentEntity>
        implements KnowledgeFilesService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final DocumentDao documentDao;
    private final ObjectMapper objectMapper;
    private final RedisUtils redisUtils;

    public KnowledgeFilesServiceImpl(KnowledgeBaseService knowledgeBaseService,
            DocumentDao documentDao,
            ObjectMapper objectMapper,
            RedisUtils redisUtils) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.documentDao = documentDao;
        this.objectMapper = objectMapper;
        this.redisUtils = redisUtils;
    }

    @Lazy
    @Autowired
    private KnowledgeFilesService self;

    @Override
    public Map<String, Object> getRAGConfig(String ragModelId) {
        return knowledgeBaseService.getRAGConfig(ragModelId);
    }

    @Override
    public PageData<KnowledgeFilesDTO> getPageList(KnowledgeFilesDTO knowledgeFilesDTO, Integer page, Integer limit) {
        log.info("=== StartGetKnowledge baseDocumentlist (Local-First Optimization) ===");
        String datasetId = knowledgeFilesDTO.getDatasetId();
        if (StringUtils.isBlank(datasetId)) {
            throw new RenException(ErrorCode.RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL);
        }

        // Full reconciliation: fetch remote documents from RAGFlow and sync them
        // immediately so remote changes are reflected in real time.
        try {
            self.syncDocumentsFromRAG(datasetId);
        } catch (Exception e) {
            log.warn("fromRAGFlowFull synchronizationDocumentFailed(NotImpactLocalQuery): datasetId={}, error={}", datasetId, e.getMessage());
        }

        // 1. Retrieve local shadow-table data (MyBatis-Plus pagination).
        Page<DocumentEntity> pageParams = new Page<>(page, limit);
        QueryWrapper<DocumentEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("dataset_id", datasetId);
        if (StringUtils.isNotBlank(knowledgeFilesDTO.getName())) {
            queryWrapper.like("name", knowledgeFilesDTO.getName());
        }
        if (StringUtils.isNotBlank(knowledgeFilesDTO.getRun())) {
            queryWrapper.eq("run", knowledgeFilesDTO.getRun());
        }
        if (StringUtils.isNotBlank(knowledgeFilesDTO.getStatus())) {
            queryWrapper.eq("status", knowledgeFilesDTO.getStatus());
        }
        queryWrapper.orderByDesc("created_at");

        // 2. Run the local query.
        Page<DocumentEntity> iPage = documentDao.selectPage(pageParams, queryWrapper);

        // 3. Convert the DTO manually.
        List<KnowledgeFilesDTO> dtoList = new ArrayList<>();
        for (DocumentEntity entity : iPage.getRecords()) {
            dtoList.add(convertEntityToDTO(entity));
        }
        PageData<KnowledgeFilesDTO> pageData = new PageData<>(dtoList, iPage.getTotal());

        // 4. Sync status dynamically, with rate limiting and safeguards.
        // [Bug fix] P1: Expand the sync allowlist so CANCEL/FAIL can also be synced
        // at a low frequency to support self-healing.
        if (pageData.getList() != null && !pageData.getList().isEmpty()) {
            KnowledgeBaseAdapter adapter = null;
            for (KnowledgeFilesDTO dto : pageData.getList()) {
                String runStatus = dto.getRun();
                // High-priority sync: RUNNING/UNSTART (5-second cooldown).
                boolean isActiveSync = "RUNNING".equals(runStatus) || "UNSTART".equals(runStatus);
                // Low-frequency self-healing sync: CANCEL/FAIL (60-second cooldown)
                // to prevent an incorrect status from being stuck indefinitely.
                boolean isRecoverySync = "CANCEL".equals(runStatus) || "FAIL".equals(runStatus);
                boolean needSync = isActiveSync || isRecoverySync;

                if (needSync) {
                    // Rate limiting: 5-second cooldown for active states and
                    // 60-second cooldown for self-healing states.
                    long cooldownMs = isActiveSync ? 5000 : 60000;
                    DocumentEntity localEntity = documentDao.selectOne(new QueryWrapper<DocumentEntity>()
                            .eq("document_id", dto.getDocumentId()));
                    if (localEntity != null && localEntity.getLastSyncAt() != null) {
                        long diff = System.currentTimeMillis() - localEntity.getLastSyncAt().getTime();
                        if (diff < cooldownMs) {
                            continue;
                        }
                    }

                    // Initialize the adapter lazily, only when a sync is needed.
                    if (adapter == null) {
                        try {
                            Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
                            adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig), ragConfig);
                        } catch (Exception e) {
                            log.warn("SyncInterruptCannotInitializeAdapter, {}", e.getMessage());
                            break;
                        }
                    }
                    // [Critical fix] Record the token count before syncing to calculate the delta.
                    Long oldTokenCount = dto.getTokenCount() != null ? dto.getTokenCount() : 0L;

                    syncDocumentStatusWithRAG(dto, adapter);

                    // Calculate the delta and update the knowledge-base statistics,
                    // matching the scheduled task behavior.
                    Long newTokenCount = dto.getTokenCount() != null ? dto.getTokenCount() : 0L;
                    Long tokenDelta = newTokenCount - oldTokenCount;
                    if (tokenDelta != 0) {
                        knowledgeBaseService.updateStatistics(datasetId, 0, 0L, tokenDelta);
                        log.info("Lazy.Sync: AmendmentsKnowledge baseStatistics, docId={}, tokenDelta={}", dto.getDocumentId(), tokenDelta);
                    }
                }
            }
        }

        log.info("Get document listSuccessTotalcount: {}", pageData.getTotal());
        return pageData;
    }

    /**
     * Convert the local record entity to a DTO, manually aligning mismatched fields
     * (size -> fileSize, type -> fileType).
     */
    private KnowledgeFilesDTO convertEntityToDTO(DocumentEntity entity) {
        if (entity == null) {
            return null;
        }
        KnowledgeFilesDTO dto = new KnowledgeFilesDTO();
        // 1. Copy the basic fields.
        BeanUtils.copyProperties(entity, dto);

        // Issue 2: Correct the ID semantics. The frontend uses id as the operation key.
        // Always map the remote documentId to the DTO's id in this module so the ID
        // remains consistent for frontend details, deletion, and other operations.
        dto.setId(entity.getDocumentId());

        // 2. Convert the local record entity to a DTO, manually aligning mismatched fields (size -> fileSize, type -> fileType).
        dto.setFileSize(entity.getSize());
        dto.setFileType(entity.getType());
        dto.setRun(entity.getRun());
        dto.setChunkCount(entity.getChunkCount());
        dto.setTokenCount(entity.getTokenCount());
        dto.setError(entity.getError());

        // 3. Deserialize custom metadata JSON (Issue 3).
        if (StringUtils.isNotBlank(entity.getMetaFields())) {
            try {
                dto.setMetaFields(objectMapper.readValue(entity.getMetaFields(),
                        new TypeReference<Map<String, Object>>() {
                        }));
            } catch (Exception e) {
                log.warn("Inverse sequence MetaFields Failed, entityId: {}, error: {}", entity.getId(), e.getMessage());
            }
        }

        // 4. Deserialize the parsing configuration JSON.
        if (StringUtils.isNotBlank(entity.getParserConfig())) {
            try {
                dto.setParserConfig(objectMapper.readValue(entity.getParserConfig(),
                        new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {
                        }));
            } catch (Exception e) {
                log.warn("Inverse sequence ParserConfig Failed, entityId: {}, error: {}", entity.getId(), e.getMessage());
            }
        }
        return dto;

    }

    /**
     * Sync document status with the actual RAG status.
     * Optimize status synchronization so the parsing state is displayed correctly.
     * Mark a document as complete only when it has chunks and parsing has taken more than 30 seconds.
     */
    /**
     * Sync document status with the actual RAG status (enhanced to accept an adapter).
     */
    private void syncDocumentStatusWithRAG(KnowledgeFilesDTO dto, KnowledgeBaseAdapter adapter) {
        if (dto == null || StringUtils.isBlank(dto.getDocumentId()) || adapter == null) {
            return;
        }

        String documentId = dto.getDocumentId();
        String datasetId = dto.getDatasetId();

        try {
            // Use a strongly typed ListReq with an ID filter to retrieve the status.
            DocumentDTO.ListReq listReq = DocumentDTO.ListReq.builder()
                    .id(documentId)
                    .page(1)
                    .pageSize(1)
                    .build();

            PageData<KnowledgeFilesDTO> remoteList = adapter.getDocumentList(datasetId, listReq);

            if (remoteList != null && remoteList.getList() != null && !remoteList.getList().isEmpty()) {
                KnowledgeFilesDTO remoteDto = remoteList.getList().get(0);
                String remoteStatus = remoteDto.getStatus();

                // Core status-alignment logic.
                boolean statusChanged = remoteStatus != null && !remoteStatus.equals(dto.getStatus());
                boolean runChanged = remoteDto.getRun() != null && !remoteDto.getRun().equals(dto.getRun());
                boolean isProcessing = "RUNNING".equals(remoteDto.getRun()) || "UNSTART".equals(remoteDto.getRun());

                // Sync if the status or run state changes, or while the file is still
                // parsing (to update progress in real time).
                if (statusChanged || runChanged || isProcessing) {
                    log.info("ShadowSyncStatusChange={}ParseMedium={}Document={}LatestStatus={}Progress={}",
                            statusChanged, isProcessing, documentId, remoteStatus, remoteDto.getProgress());

                    // 1. Sync the in-memory DTO.
                    dto.setStatus(remoteStatus);
                    dto.setRun(remoteDto.getRun());
                    dto.setProgress(remoteDto.getProgress());
                    dto.setChunkCount(remoteDto.getChunkCount());
                    dto.setTokenCount(remoteDto.getTokenCount());
                    dto.setError(remoteDto.getError());
                    dto.setProcessDuration(remoteDto.getProcessDuration());
                    dto.setThumbnail(remoteDto.getThumbnail());

                    // 2. Sync the local shadow table.
                    UpdateWrapper<DocumentEntity> updateWrapper = new UpdateWrapper<DocumentEntity>()
                            .set("status", remoteStatus)
                            .set("run", remoteDto.getRun())
                            .set("progress", remoteDto.getProgress())
                            .set("chunk_count", remoteDto.getChunkCount())
                            .set("token_count", remoteDto.getTokenCount())
                            .set("error", remoteDto.getError())
                            .set("process_duration", remoteDto.getProcessDuration())
                            .set("thumbnail", remoteDto.getThumbnail())
                            .eq("document_id", documentId)
                            .eq("dataset_id", datasetId);

                    // Sync serialized metadata.
                    if (remoteDto.getMetaFields() != null) {
                        try {
                            updateWrapper.set("meta_fields",
                                    objectMapper.writeValueAsString(remoteDto.getMetaFields()));
                        } catch (Exception e) {
                            log.warn("SyncMetadataDataSequenceizationFailed: {}", e.getMessage());
                        }
                    }

                    // Prefer the update time from RAG so local synchronization does
                    // not overwrite the business modification time.
                    Date lastUpdate = remoteDto.getUpdatedAt() != null ? remoteDto.getUpdatedAt() : new Date();
                    updateWrapper.set("updated_at", lastUpdate);
                    updateWrapper.set("last_sync_at", new Date()); // Record shadow library sync time

                    documentDao.update(null, updateWrapper);
                }
            } else {
                // Issue 6: An empty remote list may mean the document was deleted or
                // that the adapter call failed.
                // [Bug fix] P2: Mark CANCEL only when the remote service returns a
                // valid empty list. Also update last_sync_at to prevent frequent false
                // positives in combination with the P1 cooldown.
                log.warn("RemoteSyncPerceptionRAGFlow BackendEmptyDocumentlist, docId={}, CurrentLocalStatus={}",
                        documentId, dto.getRun());
                dto.setRun("CANCEL");
                dto.setError("DocumentYes.RemoteServiceMediumAlreadyisDelete");

                documentDao.update(null, new UpdateWrapper<DocumentEntity>()
                        .set("run", "CANCEL")
                        .set("error", "DocumentYes.RemoteServiceMediumAlreadyisDelete")
                        .set("updated_at", new Date())
                        .set("last_sync_at", new Date())
                        .eq("document_id", documentId));
            }
        } catch (Exception e) {
            // [Bug fix] P2: Do not mark CANCEL when the adapter call fails, to avoid
            // false positives caused by network or deserialization errors.
            // Log the error and retry during the next sync cycle.
            log.warn("SyncDocumentStatusTimeAdapterTransferuseFailed(NotTagsCANCEL), documentId: {}, error: {}",
                    documentId, e.getMessage());
        }
    }

    @Override
    public DocumentDTO.InfoVO getByDocumentId(String documentId, String datasetId) {
        if (StringUtils.isBlank(documentId) || StringUtils.isBlank(datasetId)) {
            throw new RenException(ErrorCode.RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL);
        }

        log.info("=== StartBydocumentIdGet document ===");
        log.info("documentId: {}, datasetId: {}", documentId, datasetId);

        try {
            // Get the RAG configuration.
            Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);

            // Get the adapter type.
            String adapterType = extractAdapterType(ragConfig);

            // Get an adapter instance from the adapter factory.
            KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(adapterType, ragConfig);

            // Get the document details using the adapter.
            DocumentDTO.InfoVO info = adapter.getDocumentById(datasetId, documentId);

            if (info != null) {
                log.info("Get document detailsSuccessdocumentId: {}", documentId);
                return info;
            } else {
                throw new RenException(ErrorCode.Knowledge_Base_RECORD_NOT_EXISTS);
            }

        } catch (Exception e) {
            log.error("BydocumentIdGet documentFailed: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() != null ? e.getMessage() : "null";
            if (e instanceof RenException) {
                throw (RenException) e;
            }
            throw new RenException(ErrorCode.RAG_API_ERROR, errorMessage);
        } finally {
            log.info("=== BydocumentIdGet documentOperationEnd ===");
        }
    }

    @Override
    public KnowledgeFilesDTO uploadDocument(String datasetId, MultipartFile file, String name,
            Map<String, Object> metaFields, String chunkMethod,
            Map<String, Object> parserConfig) {
        if (StringUtils.isBlank(datasetId) || file == null || file.isEmpty()) {
            throw new RenException(ErrorCode.PARAMS_GET_ERROR);
        }

        log.info("=== StartDocumentUploadOperation (Optimization of strong coherence) ===");

        // 1. Prepare (outside a transaction).
        String fileName = StringUtils.isNotBlank(name) ? name : file.getOriginalFilename();
        if (StringUtils.isBlank(fileName)) {
            throw new RenException(ErrorCode.RAG_FILE_NAME_NOT_NULL);
        }

        log.info("1. InitiateRemote upload: datasetId={}, filename={}", datasetId, fileName);

        // Get the adapter (outside a transaction).
        Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
        KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig), ragConfig);

        // Build the strongly typed request DTO.
        DocumentDTO.UploadReq uploadReq = DocumentDTO.UploadReq.builder()
                .datasetId(datasetId)
                .file(file)
                .name(fileName)
                .metaFields(metaFields)
                .build();

        // Convert the chunking method (String -> Enum).
        if (StringUtils.isNotBlank(chunkMethod)) {
            try {
                uploadReq.setChunkMethod(DocumentDTO.InfoVO.ChunkMethod.valueOf(chunkMethod.toUpperCase()));
            } catch (Exception e) {
                log.warn("InvalidChunking method: {}, WilluseAdminDefaultConfiguration", chunkMethod);
            }
        }

        // Convert the parsing configuration (Map -> DTO).
        if (parserConfig != null && !parserConfig.isEmpty()) {
            uploadReq.setParserConfig(objectMapper.convertValue(parserConfig, DocumentDTO.InfoVO.ParserConfig.class));
        }

        // Upload remotely (slow I/O, outside a transaction).
        KnowledgeFilesDTO result = adapter.uploadDocument(uploadReq);

        if (result == null || StringUtils.isBlank(result.getDocumentId())) {
            throw new RenException(ErrorCode.RAG_API_ERROR, "Remote uploadSuccessBut...NotBackendValid DocumentID");
        }

        // 2. Persist locally (call through self to activate the @Transactional proxy).
        log.info("2. Synchronously saveLocalShadowRecord: documentId={}", result.getDocumentId());
        self.saveDocumentShadow(datasetId, result, fileName, chunkMethod, parserConfig);

        log.info("=== DocumentUpload and ShadowRecordSaved successfully ===");
        return result;
    }

    /**
     * Atomically save a shadow record (upsert semantics).
     * Update the record if document_id already exists; otherwise insert it to avoid
     * a UNIQUE constraint violation.
     *
     * @return true if newly inserted; false if an existing record was updated
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean saveDocumentShadow(String datasetId, KnowledgeFilesDTO result, String originalName, String chunkMethod,
            Map<String, Object> parserConfig) {
        DocumentEntity entity = new DocumentEntity();
        entity.setDatasetId(datasetId);
        entity.setDocumentId(result.getDocumentId());
        entity.setName(StringUtils.isNotBlank(result.getName()) ? result.getName() : originalName);
        entity.setSize(result.getFileSize());
        entity.setType(getFileType(entity.getName()));
        entity.setChunkMethod(chunkMethod);

        if (parserConfig != null) {
            try {
                entity.setParserConfig(objectMapper.writeValueAsString(parserConfig));
            } catch (Exception e) {
                log.warn("SequenceizationParseConfigurationFailed: {}", e.getMessage());
            }
        }

        entity.setStatus(result.getStatus() != null ? result.getStatus() : "1");
        entity.setRun(result.getRun());
        entity.setProgress(result.getProgress());
        entity.setThumbnail(result.getThumbnail());
        entity.setProcessDuration(result.getProcessDuration());
        entity.setSourceType(result.getSourceType());
        entity.setError(result.getError());
        entity.setChunkCount(result.getChunkCount());
        entity.setTokenCount(result.getTokenCount());
        entity.setEnabled(1);

        // Persist the metadata.
        if (result.getMetaFields() != null) {
            try {
                entity.setMetaFields(objectMapper.writeValueAsString(result.getMetaFields()));
            } catch (Exception e) {
                log.warn("EnduringShadowMetadataDataFailed: {}", e.getMessage());
            }
        }

        // Prefer the timestamp from RAG; use the local time if it is unavailable.
        entity.setCreatedAt(result.getCreatedAt() != null ? result.getCreatedAt() : new Date());
        entity.setUpdatedAt(result.getUpdatedAt() != null ? result.getUpdatedAt() : new Date());

        // Upsert: update the record if document_id exists; otherwise insert it.
        DocumentEntity existing = documentDao.selectOne(
                new QueryWrapper<DocumentEntity>().eq("document_id", entity.getDocumentId()));

        if (existing != null) {
            entity.setId(existing.getId());
            entity.setCreatedAt(existing.getCreatedAt()); // Preserve the original creation time.
            documentDao.updateById(entity);
            log.info("ShadowRecordAlreadyUpdate: documentId={}", entity.getDocumentId());
            return false;
        } else {
            documentDao.insert(entity);
            // Increment the dataset's total document count when inserting a new record.
            knowledgeBaseService.updateStatistics(datasetId, 1, 0L, 0L);
            log.info("ShadowRecordAlreadyInsert: documentId={}, datasetId={}", entity.getDocumentId(), datasetId);
            return true;
        }
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void deleteDocuments(String datasetId, DocumentDTO.BatchIdReq req) {
        if (StringUtils.isBlank(datasetId) || req == null || req.getIds() == null || req.getIds().isEmpty()) {
            throw new RenException(ErrorCode.RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL);
        }

        List<String> documentIds = dedupeIds(req.getIds(), "文档");
        req.setIds(documentIds);
        log.info("=== 开始批量删除文档: datasetId={}, count={} ===", datasetId, documentIds.size());

        // 1. Pre-check permissions and statuses in bulk.
        List<DocumentEntity> entities = documentDao.selectList(
                new QueryWrapper<DocumentEntity>()
                        .eq("dataset_id", datasetId)
                        .in("document_id", documentIds));

        if (entities.size() != documentIds.size()) {
            log.warn("ComponentDocumentdoes not exist or OwnerRightException: Projected={}, Actual={}", documentIds.size(), entities.size());
            throw new RenException(ErrorCode.NO_PERMISSION);
        }

        long totalChunkDelta = 0;
        long totalTokenDelta = 0;

        for (DocumentEntity entity : entities) {
            // Reject deletion requests for documents that are still being parsed.
            // [Bug fix] Use the run field (RUNNING) to detect parsing, not the status field.
            // status="1" means enabled/normal, not parsing.
            if ("RUNNING".equals(entity.getRun())) {
                log.warn("Intercept.ParseMediumFile  DeleteRequest: docId={}", entity.getDocumentId());
                throw new RenException(ErrorCode.RAG_DOCUMENT_PARSING_DELETE_ERROR);
            }
            totalChunkDelta += entity.getChunkCount() != null ? entity.getChunkCount() : 0L;
            totalTokenDelta += entity.getTokenCount() != null ? entity.getTokenCount() : 0L;
        }

        // 2. Get the adapter (outside a transaction).
        Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
        KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig), ragConfig);

        // 3. Delete remotely.
        try {
            adapter.deleteDocument(datasetId, req);
            log.info("RemoteBatch deleteRequestSuccess");
        } catch (Exception e) {
            log.error("RemoteDeleteRequest failedAbortLocalClean up.DataNotUnanimously: {}", e.getMessage());
            throw new RenException(e.getMessage());
        }

        // 4. Atomically remove local shadow records and sync the statistics.
        self.deleteDocumentShadows(documentIds, datasetId, totalChunkDelta, totalTokenDelta);

        // 5. Clear the cache.
        try {
            String cacheKey = RedisKeys.getKnowledgeBaseCacheKey(datasetId);
            redisUtils.delete(cacheKey);
            log.info("AlreadyDeportationDatasetCache: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Deportation Redis CacheFailed: {}", e.getMessage());
        }

        log.info("=== BatchDocumentClearComplete ===");
    }

    /**
     * Atomically delete shadow records in bulk and update the parent statistics.
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteDocumentShadows(List<String> documentIds, String datasetId, Long chunkDelta, Long tokenDelta) {
        // 1. Permanently delete the records.
        int deleted = documentDao.delete(
                new QueryWrapper<DocumentEntity>()
                        .eq("dataset_id", datasetId)
                        .in("document_id", documentIds));

        if (deleted > 0) {
            // 2. Update the dataset statistics.
            knowledgeBaseService.updateStatistics(datasetId, -documentIds.size(), -chunkDelta, -tokenDelta);
            log.info("AlreadySyncButtonminusDatasetStatistics: datasetId={}, chunks={}, tokens={}", datasetId, chunkDelta, tokenDelta);
        }
    }

    /**
     * Get the file type; supports four RAG document formats.
     */
    private String getFileType(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            log.warn("File nameis emptyBackendunknownType");
            return "unknown";
        }

        try {
            int lastDotIndex = fileName.lastIndexOf('.');
            if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
                String extension = fileName.substring(lastDotIndex + 1).toLowerCase();

                // Document format.
                String[] documentTypes = { "pdf", "doc", "docx", "txt", "md", "mdx" };
                String[] spreadsheetTypes = { "csv", "xls", "xlsx" };
                String[] presentationTypes = { "ppt", "pptx" };

                // Check the document type.
                for (String type : documentTypes) {
                    if (type.equals(extension)) {
                        return "document";
                    }
                }

                // Check the spreadsheet type.
                for (String type : spreadsheetTypes) {
                    if (type.equals(extension)) {
                        return "spreadsheet";
                    }
                }
                // Check the presentation type.
                for (String type : presentationTypes) {
                    if (type.equals(extension)) {
                        return "presentation";
                    }
                }
                // Use the original extension as the file type.
                return extension;
            }
            return "unknown";
        } catch (Exception e) {
            log.error("GetFileTypeFailed: ", e);
            return "unknown";
        }
    }

    /**
     * Extract the adapter type from the RAG configuration.
     */
    private String extractAdapterType(Map<String, Object> config) {
        if (config == null) {
            throw new RenException(ErrorCode.RAG_CONFIG_NOT_FOUND);
        }

        // Extract the type field from the configuration.
        String adapterType = (String) config.get("type");
        if (StringUtils.isBlank(adapterType)) {
            throw new RenException(ErrorCode.RAG_ADAPTER_TYPE_NOT_FOUND);
        }

        // Verify that the adapter type is registered.
        if (!KnowledgeBaseAdapterFactory.isAdapterTypeRegistered(adapterType)) {
            throw new RenException(ErrorCode.RAG_ADAPTER_TYPE_NOT_SUPPORTED, "AdapterTypeNotRegistration: " + adapterType);
        }

        return adapterType;
    }

    @Override
    public boolean parseDocuments(String datasetId, List<String> documentIds) {
        if (StringUtils.isBlank(datasetId) || documentIds == null || documentIds.isEmpty()) {
            throw new RenException(ErrorCode.RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL);
        }

        log.info("=== StartParse document(splitChunk) ===");
        log.info("datasetId: {}, documentIds: {}", datasetId, documentIds);

        try {
            // Get the RAG configuration.
            Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);

            // Get the adapter type.
            String adapterType = extractAdapterType(ragConfig);

            // Get the knowledge-base adapter.
            KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(adapterType, ragConfig);

            log.debug("Parse documentparameters: documentIds: {}", documentIds);

            // Ask the adapter to parse the document.
            boolean result = adapter.parseDocuments(datasetId, documentIds);

            if (result) {
                log.info("Document parsingCommandSendSuccessReady.SyncLocalShadowLibraryStatusdatasetId: {}, documentIds: {}", datasetId, documentIds);
                // After the command succeeds, immediately set the local shadow status
                // to RUNNING and parsing (1), so the Local-First list reflects the change.
                documentDao.update(null, new UpdateWrapper<DocumentEntity>()
                        .set("run", "RUNNING")
                        .set("status", "1")
                        .set("updated_at", new Date())
                        .eq("dataset_id", datasetId)
                        .in("document_id", documentIds));

                log.info("DocumentLocalStatusAlreadyUpdate as  RUNNING");
            } else {
                log.error("Document parsingFaileddatasetId: {}, documentIds: {}", datasetId, documentIds);
                throw new RenException(ErrorCode.RAG_API_ERROR, "Document parsingFailed");
            }

            return result;

        } catch (Exception e) {
            log.error("Parse documentFailed: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() != null ? e.getMessage() : "null";
            if (e instanceof RenException) {
                throw (RenException) e;
            }
            throw new RenException(ErrorCode.RAG_API_ERROR, errorMessage);
        } finally {
            log.info("=== Parse documentOperationEnd ===");
        }
    }

    @Override
    public ChunkDTO.ListVO listChunks(String datasetId, String documentId, ChunkDTO.ListReq req) {
        if (StringUtils.isBlank(datasetId) || StringUtils.isBlank(documentId)) {
            throw new RenException(ErrorCode.RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL);
        }

        log.info("=== StartlistChunk: datasetId={}, documentId={}, req={} ===", datasetId, documentId, req);

        try {
            Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
            KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig),
                    ragConfig);

            ChunkDTO.ListVO result = adapter.listChunks(datasetId, documentId, req);
            log.info("ChunklistGetSuccess: datasetId={}, total={}", datasetId, result.getTotal());
            return result;
        } catch (Exception e) {
            log.error("listChunkFailed: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() != null ? e.getMessage() : "null";
            if (e instanceof RenException) {
                throw (RenException) e;
            }
            throw new RenException(ErrorCode.RAG_API_ERROR, errorMessage);
        } finally {
            log.info("=== listChunkOperationEnd ===");
        }
    }

    /**
     * 召回请求的 ID 数量上限，挡住整串 list 进 IN 查询造成的资源放大。
     */
    private static final int MAX_BATCH_IDS = 100;

    /**
     * 去重，不限长。文档批量删除会一次带上整库文档。
     */
    private List<String> dedupeIds(List<String> ids, String label) {
        if (CollectionUtils.isEmpty(ids)) {
            throw new RenException(ErrorCode.NOT_NULL, label);
        }
        List<String> distinct = ids.stream().filter(StringUtils::isNotBlank).distinct().toList();
        if (distinct.isEmpty()) {
            throw new RenException(ErrorCode.NOT_NULL, label);
        }
        return distinct;
    }

    /**
     * 去重 + 限长，空值给出可读错误。
     */
    private List<String> normalizeIds(List<String> ids, String label) {
        List<String> distinct = dedupeIds(ids, label);
        if (distinct.size() > MAX_BATCH_IDS) {
            throw new RenException(ErrorCode.PARAM_VALIDATE_FAILED, label + "数量超过上限 " + MAX_BATCH_IDS);
        }
        return distinct;
    }

    /**
     * 校验 document_id 归属。影子表 dataset_id 存的是 RAG 侧 id，allowedDatasetIds 必须同空间。
     */
    private void validateDocumentIds(List<String> documentIds, Collection<String> allowedDatasetIds) {
        if (CollectionUtils.isEmpty(documentIds)) {
            return;
        }
        Map<String, String> datasetByDocument = new HashMap<>();
        for (DocumentEntity entity : documentDao.selectList(
                new QueryWrapper<DocumentEntity>().in("document_id", documentIds))) {
            datasetByDocument.putIfAbsent(entity.getDocumentId(), entity.getDatasetId());
        }
        for (String documentId : documentIds) {
            String ownerDatasetId = datasetByDocument.get(documentId);
            // 影子表查不到就无法确认归属，一律拒绝
            if (ownerDatasetId == null) {
                throw new RenException(ErrorCode.PARAM_VALIDATE_FAILED, "文档不存在或未同步");
            }
            if (!allowedDatasetIds.contains(ownerDatasetId)) {
                throw new RenException(ErrorCode.NO_PERMISSION);
            }
        }
    }

    /**
     * 服务端身份指纹：type + base_url + api_key。仅内存比较，不进日志与异常信息。
     */
    private String ragServerFingerprint(Map<String, Object> config) {
        String baseUrl = configValue(config, "base_url", "baseUrl");
        String apiKey = configValue(config, "api_key", "apiKey");
        if (StringUtils.isBlank(baseUrl)) {
            throw new RenException(ErrorCode.RAG_API_ERROR_URL_NULL);
        }
        if (StringUtils.isBlank(apiKey)) {
            throw new RenException(ErrorCode.RAG_API_ERROR_API_KEY_NULL);
        }
        String type = config.get("type") == null ? "" : String.valueOf(config.get("type"));
        return type + "\u0001" + baseUrl.trim() + "\u0001" + apiKey.trim();
    }

    /**
     * 兼容 snake_case / camelCase 两套键名。
     */
    private String configValue(Map<String, Object> config, String snakeKey, String camelKey) {
        Object value = config.containsKey(snakeKey) ? config.get(snakeKey) : config.get(camelKey);
        return value == null ? "" : String.valueOf(value);
    }

    private Map<String, Object> getRetrievalConfig(List<String> requestedIds, RetrievalDTO.TestReq req) {
        Long userId = SecurityUser.getUserId();
        // 请求 id 可能是 dataset_id 或本地主键，一次查询同时完成归属校验与归一化
        Map<String, KnowledgeBaseDTO> byRequestId = new HashMap<>();
        for (KnowledgeBaseDTO dataset : knowledgeBaseService.getByDatasetIdList(requestedIds)) {
            if (dataset.getId() != null) {
                byRequestId.put(dataset.getId(), dataset);
            }
            if (dataset.getDatasetId() != null) {
                byRequestId.put(dataset.getDatasetId(), dataset);
            }
        }

        List<String> datasetIds = new ArrayList<>();
        Set<String> modelIds = new LinkedHashSet<>();
        for (String requestedId : requestedIds) {
            KnowledgeBaseDTO dataset = byRequestId.get(requestedId);
            if (userId == null || dataset == null || StringUtils.isBlank(dataset.getDatasetId())
                    || !userId.equals(dataset.getCreator())) {
                throw new RenException(ErrorCode.NO_PERMISSION);
            }
            if (StringUtils.isBlank(dataset.getRagModelId())) {
                throw new RenException(ErrorCode.RAG_CONFIG_NOT_FOUND);
            }
            if (!datasetIds.contains(dataset.getDatasetId())) {
                datasetIds.add(dataset.getDatasetId());
            }
            modelIds.add(dataset.getRagModelId());
        }

        // 回写归一化后的 id，供后续文档归属校验使用
        req.setDatasetIds(datasetIds);

        // 一次检索只用一份配置，同实例多配置可联合检索
        Map<String, Object> ragConfig = null;
        String fingerprint = null;
        for (String modelId : modelIds) {
            Map<String, Object> config = knowledgeBaseService.getRAGConfig(modelId);
            String current = ragServerFingerprint(config);
            if (ragConfig == null) {
                ragConfig = config;
                fingerprint = current;
            } else if (!fingerprint.equals(current)) {
                throw new RenException(ErrorCode.PARAMS_GET_ERROR);
            }
        }
        return ragConfig;
    }

    @Override
    public RetrievalDTO.ResultVO retrievalTest(RetrievalDTO.TestReq req) {
        // 参数与归属校验放在 try 外，避免 4xx 被记成 RAG 调用失败
        List<String> requestedIds = normalizeIds(req.getDatasetIds(), "知识库");
        if (!CollectionUtils.isEmpty(req.getDocumentIds())) {
            req.setDocumentIds(normalizeIds(req.getDocumentIds(), "文档"));
        }

        log.info("=== 开始召回测试: datasetIds={}, question={} ===", requestedIds, req.getQuestion());

        Map<String, Object> ragConfig = getRetrievalConfig(requestedIds, req);
        validateDocumentIds(req.getDocumentIds(), req.getDatasetIds());

        try {
            KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig),
                    ragConfig);

            RetrievalDTO.ResultVO result = adapter.retrievalTest(req);
            log.info("Retrieval testSuccess: total={}", result != null ? result.getTotal() : 0);
            return result;
        } catch (Exception e) {
            log.error("Retrieval testFailed: {}", e.getMessage(), e);
            String errorMessage = e.getMessage() != null ? e.getMessage() : "null";
            if (e instanceof RenException) {
                throw (RenException) e;
            }
            throw new RenException(ErrorCode.RAG_API_ERROR, errorMessage);
        } finally {
            log.info("=== Retrieval testOperationEnd ===");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDocumentsByDatasetId(String datasetId) {
        log.info("Cascade CleaningDatasetDocument: datasetId={}", datasetId);
        List<DocumentEntity> list = documentDao
                .selectList(new QueryWrapper<DocumentEntity>().eq("dataset_id", datasetId));
        if (list == null || list.isEmpty())
            return;

        List<String> docIds = list.stream().map(DocumentEntity::getDocumentId).toList();

        // Wrap the existing deletion logic, including permanent deletion from RAG.
        DocumentDTO.BatchIdReq req = DocumentDTO.BatchIdReq.builder().ids(docIds).build();
        this.deleteDocuments(datasetId, req);
    }

    @Override
    public int syncDocumentsFromRAG(String datasetId) {
        log.info("=== StartfromRAGFlowFull synchronizationDocumentPresent.LocalShadowTable: datasetId={} ===", datasetId);

        // 1. Get the adapter.
        Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
        KnowledgeBaseAdapter adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig), ragConfig);

        // 2. Fetch all remote documents page by page.
        List<KnowledgeFilesDTO> allRemoteDocs = new ArrayList<>();
        int pageNum = 1;
        int pageSize = 100;
        long totalRemote = Long.MAX_VALUE;

        while ((long) (pageNum - 1) * pageSize < totalRemote) {
            DocumentDTO.ListReq req = DocumentDTO.ListReq.builder()
                    .page(pageNum)
                    .pageSize(pageSize)
                    .build();
            PageData<KnowledgeFilesDTO> remotePage = adapter.getDocumentList(datasetId, req);
            if (remotePage == null || remotePage.getList() == null || remotePage.getList().isEmpty()) {
                break;
            }
            allRemoteDocs.addAll(remotePage.getList());
            totalRemote = remotePage.getTotal();
            pageNum++;
        }

        // 3. Get the documents that already exist locally.
        List<DocumentEntity> localDocs = documentDao.selectList(
                new QueryWrapper<DocumentEntity>().eq("dataset_id", datasetId));
        Set<String> localDocIds = localDocs.stream()
                .map(DocumentEntity::getDocumentId)
                .collect(Collectors.toSet());

        // 4. Build the set of remote document IDs.
        Set<String> remoteDocIds = allRemoteDocs.stream()
                .map(KnowledgeFilesDTO::getDocumentId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 5. Add remote documents that are missing locally.
        List<KnowledgeFilesDTO> newDocs = allRemoteDocs.stream()
                .filter(doc -> doc.getDocumentId() != null && !localDocIds.contains(doc.getDocumentId()))
                .collect(Collectors.toList());

        int syncCount = 0;
        if (!newDocs.isEmpty()) {
            for (KnowledgeFilesDTO doc : newDocs) {
                try {
                    self.saveDocumentShadow(datasetId, doc, doc.getName(), doc.getChunkMethod(), doc.getParserConfig());
                    // Sync the token/chunk statistics from the remote document.
                    Long tokenCount = doc.getTokenCount() != null ? doc.getTokenCount() : 0L;
                    long chunkCount = doc.getChunkCount() != null ? doc.getChunkCount().longValue() : 0L;
                    if (tokenCount > 0 || chunkCount > 0) {
                        knowledgeBaseService.updateStatistics(datasetId, 0, chunkCount, tokenCount);
                    }
                    syncCount++;
                } catch (Exception e) {
                    log.warn("SyncsingleDocumentShadowRecordFailed: docId={}, error={}", doc.getDocumentId(), e.getMessage());
                }
            }
            log.info("fromRAGFlowAddSync {} individualDocumentShadowRecord, datasetId={}", syncCount, datasetId);
        }

        // 6. Remove shadow records that remain locally but no longer exist remotely.
        List<DocumentEntity> deletedDocs = localDocs.stream()
                .filter(entity -> !remoteDocIds.contains(entity.getDocumentId()))
                .collect(Collectors.toList());

        if (!deletedDocs.isEmpty()) {
            List<String> deletedDocIds = new ArrayList<>();
            long totalChunkDelta = 0;
            long totalTokenDelta = 0;

            for (DocumentEntity entity : deletedDocs) {
                deletedDocIds.add(entity.getDocumentId());
                totalChunkDelta += entity.getChunkCount() != null ? entity.getChunkCount() : 0L;
                totalTokenDelta += entity.getTokenCount() != null ? entity.getTokenCount() : 0L;
            }
            try {
                self.deleteDocumentShadows(deletedDocIds, datasetId, totalChunkDelta, totalTokenDelta);
                log.info("Clear FarDeleted  ShadowRecord: {} individual, datasetId={}", deletedDocs.size(), datasetId);
            } catch (Exception e) {
                log.warn("Clear FarDeleted  ShadowRecordFailed: datasetId={}, error={}", datasetId, e.getMessage());
            }
        }

        // 7. Fully update documents present both remotely and locally, using the
        // remote document as the source of truth for all fields.
        // Handle cases such as RAGFlow reusing a documentId during re-upload or
        // metadata changing after a remote edit.
        Map<String, KnowledgeFilesDTO> remoteDocMap = allRemoteDocs.stream()
                .filter(doc -> doc.getDocumentId() != null)
                .collect(Collectors.toMap(KnowledgeFilesDTO::getDocumentId, doc -> doc, (a, b) -> b));

        Map<String, DocumentEntity> localDocMap = localDocs.stream()
                .collect(Collectors.toMap(DocumentEntity::getDocumentId, e -> e, (a, b) -> b));

        int updateCount = 0;
        for (Map.Entry<String, KnowledgeFilesDTO> entry : remoteDocMap.entrySet()) {
            String docId = entry.getKey();
            DocumentEntity local = localDocMap.get(docId);
            if (local == null) {
                continue; // Not here.,By Steps5Process
            }
            KnowledgeFilesDTO remote = entry.getValue();

            // Update all fields from the remote source so local data matches RAGFlow.
            UpdateWrapper<DocumentEntity> updateWrapper = new UpdateWrapper<DocumentEntity>()
                    .set("run", remote.getRun())
                    .set("status", remote.getStatus() != null ? remote.getStatus() : local.getStatus())
                    .set("progress", remote.getProgress())
                    .set("chunk_count", remote.getChunkCount())
                    .set("token_count", remote.getTokenCount())
                    .set("size", remote.getFileSize())
                    .set("error", remote.getError())
                    .set("process_duration", remote.getProcessDuration())
                    .set("updated_at", new Date())
                    .set("last_sync_at", new Date())
                    .eq("document_id", docId)
                    .eq("dataset_id", datasetId);

            if (remote.getName() != null) {
                updateWrapper.set("name", remote.getName());
            }
            if (remote.getThumbnail() != null) {
                updateWrapper.set("thumbnail", remote.getThumbnail());
            }
            if (remote.getMetaFields() != null) {
                try {
                    updateWrapper.set("meta_fields", objectMapper.writeValueAsString(remote.getMetaFields()));
                } catch (Exception e) {
                    log.warn("SyncUpdateMetadataDataSequenceizationFailed: docId={}, error={}", docId, e.getMessage());
                }
            }

            documentDao.update(null, updateWrapper);

            // Sync statistic differences and correct the parent table when chunk/token counts change.
            Long remoteTokenCount = remote.getTokenCount() != null ? remote.getTokenCount() : 0L;
            Long localTokenCount = local.getTokenCount() != null ? local.getTokenCount() : 0L;
            long remoteChunkCount = remote.getChunkCount() != null ? remote.getChunkCount().longValue() : 0L;
            long localChunkCount = local.getChunkCount() != null ? local.getChunkCount().longValue() : 0L;
            long tokenDelta = remoteTokenCount - localTokenCount;
            long chunkDelta = remoteChunkCount - localChunkCount;
            if (tokenDelta != 0 || chunkDelta != 0) {
                knowledgeBaseService.updateStatistics(datasetId, 0, chunkDelta, tokenDelta);
                log.info("ShadowUpdate: AmendmentsKnowledge baseStatistics, docId={}, chunkDelta={}, tokenDelta={}", docId, chunkDelta, tokenDelta);
            }

            updateCount++;
        }

        if (syncCount == 0 && deletedDocs.isEmpty() && updateCount == 0) {
            log.info("LocalShadowTableAlready and RAGFlowTotalSync, datasetId={}", datasetId);
        } else {
            log.info("SyncComplete: Add={}, Clear={}, Update={}, datasetId={}", syncCount, deletedDocs.size(), updateCount, datasetId);
        }

        return syncCount;
    }

    @Override
    public void syncRunningDocuments() {
        // 1. Find all documents in the RUNNING state.
        List<DocumentEntity> runningDocs = documentDao.selectList(
                new QueryWrapper<DocumentEntity>()
                        .eq("run", "RUNNING")
                        .eq("status", "1") // Syncable documents only
        );

        if (runningDocs == null || runningDocs.isEmpty()) {
            return;
        }

        log.info("Scheduled task: Found {} individualDocumentIn progressParseMediumStartSync...", runningDocs.size());

        // 2. Group by DatasetID and reuse the adapter.
        Map<String, List<DocumentEntity>> groupedDocs = runningDocs.stream()
                .collect(Collectors.groupingBy(DocumentEntity::getDatasetId));

        groupedDocs.forEach((datasetId, docs) -> {
            KnowledgeBaseAdapter adapter = null;
            try {
                // Initialize the adapter once per dataset.
                Map<String, Object> ragConfig = knowledgeBaseService.getRAGConfigByDatasetId(datasetId);
                adapter = KnowledgeBaseAdapterFactory.getAdapter(extractAdapterType(ragConfig), ragConfig);
            } catch (Exception e) {
                log.warn("Cannot as Dataset {} InitializeAdapterSkipSync: {}", datasetId, e.getMessage());
                return;
            }

            for (DocumentEntity doc : docs) {
                try {
                    // Build a temporary DTO for the sync method.
                    KnowledgeFilesDTO dto = convertEntityToDTO(doc);
                    // Record the token count before syncing.
                    Long oldTokenCount = dto.getTokenCount() != null ? dto.getTokenCount() : 0L;

                    syncDocumentStatusWithRAG(dto, adapter);

                    // 3. [Critical fix] Calculate the delta and update the knowledge-base statistics.
                    Long newTokenCount = dto.getTokenCount() != null ? dto.getTokenCount() : 0L;
                    Long tokenDelta = newTokenCount - oldTokenCount;

                    // Update the statistics only when the status becomes SUCCESS and the token count changes.
                    if (tokenDelta != 0) {
                        knowledgeBaseService.updateStatistics(datasetId, 0, 0L, tokenDelta);
                        log.info("Scheduled task: SyncAmendmentsKnowledge baseStatistics, docId={}, tokenDelta={}", dto.getDocumentId(), tokenDelta);
                    }
                } catch (Exception e) {
                    log.error("SyncDocument {} Failed: {}", doc.getDocumentId(), e.getMessage());
                }
            }
        });
    }
}
