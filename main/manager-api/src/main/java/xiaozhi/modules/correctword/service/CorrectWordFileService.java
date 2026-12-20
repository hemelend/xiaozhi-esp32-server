package xiaozhi.modules.correctword.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.modules.correctword.dto.CorrectWordFileCreateDTO;
import xiaozhi.modules.correctword.vo.CorrectWordFileVO;
import xiaozhi.modules.correctword.vo.CorrectWordSimpleVO;

public interface CorrectWordFileService {

    /**
     * Create a word-replacement file.
     *
     * @param dto Creation parameters.
     * @return File VO.
     */
    CorrectWordFileVO createFile(CorrectWordFileCreateDTO dto);

    /**
     * Update a word-replacement file (replace all entries).
     *
     * @param fileId File ID.
     * @param dto    Update parameters.
     */
    void updateFile(String fileId, CorrectWordFileCreateDTO dto);

    /**
     * Get the current user's word-replacement file list.
     *
     * @param params Pagination parameters.
     * @return Paginated data.
     */
    PageData<CorrectWordFileVO> listFiles(Map<String, Object> params);

    /**
     * Get the current user's word-replacement files without pagination (for dropdowns).
     *
     * @return File list.
     */
    List<CorrectWordFileVO> listAllFiles();

    /**
     * Get the original file content (for download).
     *
     * @param fileId File ID.
     * @return File entity.
     */
    CorrectWordFileVO getFileContent(String fileId);

    /**
     * Delete a word-replacement file, all its entries, and related records.
     *
     * @param fileId File ID.
     */
    void deleteFile(String fileId);

    /**
     * Delete the association between an agent and a word-replacement file without
     * deleting the file itself.
     *
     * @param agentId Agent ID.
     */
    void deleteMappingsByAgentId(String agentId);

    /**
     * Get all word-replacement entries for an agent in a compact format for devices.
     *
     * @param agentId Agent ID.
     * @return Word-replacement list.
     */
    List<CorrectWordSimpleVO> getAllItemsByAgentId(String agentId);

    /**
     * Get the IDs of word-replacement files associated with an agent.
     *
     * @param agentId Agent ID.
     * @return File ID list.
     */
    List<String> getAgentCorrectWordFileIds(String agentId);

    /**
     * Save the word-replacement files associated with an agent (replace all associations).
     *
     * @param agentId Agent ID.
     * @param fileIds File ID list.
     */
    void saveAgentCorrectWords(String agentId, List<String> fileIds);

    /**
     * Delete multiple word-replacement files.
     *
     * @param fileIds File ID list.
     */
    void batchDeleteFiles(List<String> fileIds);
}
