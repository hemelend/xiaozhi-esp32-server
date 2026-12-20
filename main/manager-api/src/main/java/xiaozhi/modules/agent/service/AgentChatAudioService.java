package xiaozhi.modules.agent.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;

import xiaozhi.modules.agent.entity.AgentChatAudioEntity;

/**
 * Smart Body Chat Audio Data Sheet Processingservice
 *
 * @author Goody
 * @version 1.0, 2025/5/8
 * @since 1.0.0
 */
public interface AgentChatAudioService extends IRepository<AgentChatAudioEntity> {
    /**
     * Save Audio Data
     *
     * @param audioData Audio Data
     * @return AudioID
     */
    String saveAudio(byte[] audioData);

    /**
     * Get Audio Data
     *
     * @param audioId AudioID
     * @return Audio Data
     */
    byte[] getAudio(String audioId);
}
