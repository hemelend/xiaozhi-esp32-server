package xiaozhi.modules.knowledge.service;

import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import xiaozhi.common.page.PageData;
import xiaozhi.modules.knowledge.dto.KnowledgeFilesDTO;
import xiaozhi.modules.knowledge.dto.document.ChunkDTO;
import xiaozhi.modules.knowledge.dto.document.RetrievalDTO;
import xiaozhi.modules.knowledge.dto.document.DocumentDTO;

/**
 * Knowledge-base document service interface.
 */
public interface KnowledgeFilesService {

        /**
         * Retrieve a paginated document list.
         *
         * @param knowledgeFilesDTO query conditions
         * @param page page number
         * @param limit number of items per page
         * @return paginated data
         */
        PageData<KnowledgeFilesDTO> getPageList(KnowledgeFilesDTO knowledgeFilesDTO, Integer page, Integer limit);

        /**
         * Get document details by document ID and knowledge-base ID.
         *
         * @param documentId document ID
         * @param datasetId knowledge-base ID
         * @return document details (strongly typed InfoVO)
         */
        DocumentDTO.InfoVO getByDocumentId(String documentId, String datasetId);

        /**
         * Upload a document to the knowledge base.
         *
         * @param datasetId knowledge-base ID
         * @param file file to upload
         * @param name document name
         * @param metaFields metadata fields
         * @param chunkMethod chunking method
         * @param parserConfig parser configuration
         * @return information about the uploaded document
         */
        KnowledgeFilesDTO uploadDocument(String datasetId, MultipartFile file, String name,
                        Map<String, Object> metaFields, String chunkMethod,
                        Map<String, Object> parserConfig);

        /**
         * Delete documents in bulk.
         *
         * @param datasetId knowledge-base ID
         * @param req deletion request parameters (including document IDs)
         */
        void deleteDocuments(String datasetId, DocumentDTO.BatchIdReq req);

        /**
         * Get the RAG configuration.
         *
         * @param ragModelId RAG model configuration ID
         * @return RAG configuration
         */
        Map<String, Object> getRAGConfig(String ragModelId);

        /**
         * Parse documents (chunking).
         *
         * @param datasetId knowledge-base ID
         * @param documentIds list of document IDs
         * @return parsing result
         */
        boolean parseDocuments(String datasetId, List<String> documentIds);

        /**
         * List the chunks for a document.
         *
         * @param datasetId knowledge-base ID
         * @param documentId document ID
         * @param req chunk-list request parameters
         * @return chunk-list information
         */
        ChunkDTO.ListVO listChunks(String datasetId, String documentId, ChunkDTO.ListReq req);

        /**
         * Test retrieval.
         *
         * @param req retrieval test request parameters
         * @return retrieval test result
         */
        RetrievalDTO.ResultVO retrievalTest(RetrievalDTO.TestReq req);

        /**
         * Save a document shadow record.
         */
        boolean saveDocumentShadow(String datasetId, KnowledgeFilesDTO result, String originalName, String chunkMethod,
                        Map<String, Object> parserConfig);

        /**
         * Delete document shadow records in bulk and update the statistics.
         *
         * @param documentIds list of document IDs
         * @param datasetId dataset ID
         * @param chunkDelta total number of chunks to subtract
         * @param tokenDelta total number of tokens to subtract
         */
        void deleteDocumentShadows(List<String> documentIds, String datasetId, Long chunkDelta, Long tokenDelta);

        /**
         * Delete all documents associated with a dataset (for cascading deletion).
         *
         * @param datasetId dataset ID
         */
        void deleteDocumentsByDatasetId(String datasetId);

        /**
         * Sync all documents in the RUNNING state (called by a scheduled task).
         */
        void syncRunningDocuments();

        /**
         * Fully sync documents from RAGFlow to the local shadow table.
         * Fetch all remote documents, compare them with the local shadow table, and
         * insert any missing records.
         *
         * @param datasetId dataset ID
         * @return number of newly synced documents
         */
        int syncDocumentsFromRAG(String datasetId);
}
