package xiaozhi.modules.agent.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * Smart Body Configuration Template
 * 
 * @TableName ai_agent_template
 */
@TableName(value = "ai_agent_template")
@Data
public class AgentTemplateEntity implements Serializable {
    /**
     * Only ID of the smart body
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * Smart Encoding
     */
    private String agentCode;

    /**
     * Smart Name
     */
    private String agentName;

    /**
     * Voice recognition model identification
     */
    private String asrModelId;

    /**
     * Voice action detection identifier
     */
    private String vadModelId;

    /**
     * Large language model identification
     */
    private String llmModelId;

    /**
     * VLLMModel Identification
     */
    private String vllmModelId;

    /**
     * Language synthesis model identification
     */
    private String ttsModelId;

    /**
     * Sound Identification
     */
    private String ttsVoiceId;

    /**
     * Sound Language
     */
    private String ttsLanguage;

    /**
     * TTSVolume
     */
    private Integer ttsVolume;

    /**
     * TTSSpeed
     */
    private Integer ttsRate;

    /**
     * TTSSound
     */
    private Integer ttsPitch;

    /**
     * Memory model identification
     */
    private String memModelId;

    /**
     * Intentional model identification
     */
    private String intentModelId;

    /**
     * Chat Record Configuration(0No record 1Record text only 2Record text and voice)
     */
    private Integer chatHistoryConf;

    /**
     * Role setting parameters
     */
    private String systemPrompt;

    /**
     * Summarizing memory
     */
    private String summaryMemory;
    /**
     * Language encoding
     */
    private String langCode;

    /**
     * Interactive languages
     */
    private String language;

    /**
     * Sort weights
     */
    private Integer sort;

    /**
     * Creator ID
     */
    private Long creator;

    /**
     * Created
     */
    private Date createdAt;

    /**
     * Updateer ID
     */
    private Long updater;

    /**
     * Update Time
     */
    private Date updatedAt;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}