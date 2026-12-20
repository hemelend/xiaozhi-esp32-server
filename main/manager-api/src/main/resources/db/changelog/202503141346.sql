-- Model supplier table
DROP TABLE IF EXISTS `ai_model_provider`;
CREATE TABLE `ai_model_provider` (
    `id` VARCHAR(32) NOT NULL COMMENT 'Primary key',
    `model_type` VARCHAR(20) COMMENT 'Model type(Memory/ASR/VAD/LLM/TTS)',
    `provider_code` VARCHAR(50) COMMENT 'ProviderType',
    `name` VARCHAR(50) COMMENT 'ProviderName',
    `fields` JSON COMMENT 'ProviderFieldList(JSONFormat)',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'Sort',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_model_provider_model_type` (`model_type`) COMMENT 'CreateModel typeStore it under，For quick search for specifiedTypeAll of it.ProviderInformation'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Model configurationTable';

-- Model Profile
DROP TABLE IF EXISTS `ai_model_config`;
CREATE TABLE `ai_model_config` (
    `id` VARCHAR(32) NOT NULL COMMENT 'Primary key',
    `model_type` VARCHAR(20) COMMENT 'Model type(Memory/ASR/VAD/LLM/TTS)',
    `model_code` VARCHAR(50) COMMENT 'ModelCode(LikeAliLLM、DoubaoTTS)',
    `model_name` VARCHAR(50) COMMENT 'Model name',
    `is_default` TINYINT(1) DEFAULT 0 COMMENT 'WhetherDefaultConfiguration(0No 1Yes)',
    `is_enabled` TINYINT(1) DEFAULT 0 COMMENT 'WhetherEnable',
    `config_json` JSON COMMENT 'Model configuration(JSONFormat)',
    `doc_link` VARCHAR(200) COMMENT 'OfficialDocumentationLink',
    `remark` VARCHAR(255) COMMENT 'Remarks',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'Sort',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_model_config_model_type` (`model_type`) COMMENT 'CreateModel typeStore it under，For quick search for specifiedTypeAll of it.ConfigurationInformation'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Model configurationTable';

-- TTS Sound watch
DROP TABLE IF EXISTS `ai_tts_voice`;
CREATE TABLE `ai_tts_voice` (
    `id` VARCHAR(32) NOT NULL COMMENT 'Primary key',
    `tts_model_id` VARCHAR(32) COMMENT 'Correspond TTS ModelPrimary key',
    `name` VARCHAR(20) COMMENT 'Voice name',
    `tts_voice` VARCHAR(50) COMMENT 'VoiceCode',
    `languages` VARCHAR(50) COMMENT 'Language',
    `voice_demo` VARCHAR(500) DEFAULT NULL COMMENT 'Voice Demo',
    `remark` VARCHAR(255) COMMENT 'Remarks',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'Sort',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_tts_voice_tts_model_id` (`tts_model_id`) COMMENT 'Create TTS ModelPrimary keyStore it under，For quick search of counterpartsModelYes.VoiceInformation'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TTS VoiceTable';

-- Agent Configuration Template
DROP TABLE IF EXISTS `ai_agent_template`;
CREATE TABLE `ai_agent_template` (
    `id` VARCHAR(32) NOT NULL COMMENT 'AgentUnique identifier',
    `agent_code` VARCHAR(36) COMMENT 'AgentCode',
    `agent_name` VARCHAR(64) COMMENT 'AgentName',
    `asr_model_id` VARCHAR(32) COMMENT 'Speech recognitionModelIdentifier',
    `vad_model_id` VARCHAR(64) COMMENT 'Voice Action TestingIdentifier',
    `llm_model_id` VARCHAR(32) COMMENT 'LargeLanguageModelIdentifier',
    `tts_model_id` VARCHAR(32) COMMENT 'Text-to-speechModelIdentifier',
    `tts_voice_id` VARCHAR(32) COMMENT 'VoiceIdentifier',
    `mem_model_id` VARCHAR(32) COMMENT 'MemoryModelIdentifier',
    `intent_model_id` VARCHAR(32) COMMENT 'IntentionModelIdentifier',
    `system_prompt` TEXT COMMENT 'RoleSetParameter',
    `lang_code` VARCHAR(10) COMMENT 'LanguageCode',
    `language` VARCHAR(10) COMMENT 'Interactive languages',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'SortWeight',
    `creator` BIGINT COMMENT 'Creator ID',
    `created_at` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho ID',
    `updated_at` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentConfigurationTemplateTable';

-- Agent Configuration Table
DROP TABLE IF EXISTS `ai_agent`;
CREATE TABLE `ai_agent` (
    `id` VARCHAR(32) NOT NULL COMMENT 'AgentUnique identifier',
    `user_id` BIGINT COMMENT 'Belongs to user ID',
    `agent_code` VARCHAR(36) COMMENT 'AgentCode',
    `agent_name` VARCHAR(64) COMMENT 'AgentName',
    `asr_model_id` VARCHAR(32) COMMENT 'Speech recognitionModelIdentifier',
    `vad_model_id` VARCHAR(64) COMMENT 'Voice Action TestingIdentifier',
    `llm_model_id` VARCHAR(32) COMMENT 'LargeLanguageModelIdentifier',
    `tts_model_id` VARCHAR(32) COMMENT 'Text-to-speechModelIdentifier',
    `tts_voice_id` VARCHAR(32) COMMENT 'VoiceIdentifier',
    `mem_model_id` VARCHAR(32) COMMENT 'MemoryModelIdentifier',
    `intent_model_id` VARCHAR(32) COMMENT 'IntentionModelIdentifier',
    `system_prompt` TEXT COMMENT 'RoleSetParameter',
    `lang_code` VARCHAR(10) COMMENT 'LanguageCode',
    `language` VARCHAR(10) COMMENT 'Interactive languages',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'SortWeight',
    `creator` BIGINT COMMENT 'Creator ID',
    `created_at` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho ID',
    `updated_at` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_agent_user_id` (`user_id`) COMMENT 'CreateUserStore it under，For quick searchUserDownAgent Information'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentConfigurationTable';

-- Device Information Sheet
DROP TABLE IF EXISTS `ai_device`;
CREATE TABLE `ai_device` (
    `id` VARCHAR(32) NOT NULL COMMENT 'DeviceUnique identifier',
    `user_id` BIGINT COMMENT 'AssociationUser ID',
    `mac_address` VARCHAR(50) COMMENT 'MAC Address',
    `last_connected_at` DATETIME COMMENT 'Finally.ConnectionTime',
    `auto_update` TINYINT UNSIGNED DEFAULT 0 COMMENT 'AutomaticUpdateSwitches(0 Close/1 Open)',
    `board` VARCHAR(50) COMMENT 'DeviceHardware Model',
    `alias` VARCHAR(64) DEFAULT NULL COMMENT 'DeviceAlias',
    `agent_id` VARCHAR(32) COMMENT 'Agent ID',
    `app_version` VARCHAR(20) COMMENT 'Firmware versionNo. No.',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'Sort',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_device_created_at` (`mac_address`) COMMENT 'CreatemacStore it under，For quick searchDevice information'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Device informationTable';

-- Soundprint recognition form
DROP TABLE IF EXISTS `ai_voiceprint`;
CREATE TABLE `ai_voiceprint` (
    `id` VARCHAR(32) NOT NULL COMMENT 'VoiceprintUnique identifier',
    `name` VARCHAR(64) COMMENT 'Voiceprint name',
    `user_id` BIGINT COMMENT 'User ID（AssociationUserTable）',
    `agent_id` VARCHAR(32) COMMENT 'AssociationAgent ID',
    `agent_code` VARCHAR(36) COMMENT 'AssociationAgentCode',
    `agent_name` VARCHAR(36) COMMENT 'AssociationAgentName',
    `description` VARCHAR(255) COMMENT 'VoiceprintDescription',
    `embedding` LONGTEXT COMMENT 'VoiceprintCharacteristic vector（JSON arrayFormat）',
    `memory` TEXT COMMENT 'Association memoryData',
    `sort` INT UNSIGNED DEFAULT 0 COMMENT 'SortWeight',
    `creator` BIGINT COMMENT 'Creator ID',
    `created_at` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho ID',
    `updated_at` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VoiceprintIdentificationTable';

-- Dialogue history table
DROP TABLE IF EXISTS `ai_chat_history`;
CREATE TABLE `ai_chat_history` (
    `id` VARCHAR(32) NOT NULL COMMENT 'DialogueNumber',
    `user_id` BIGINT COMMENT 'UserNumber',
    `agent_id` VARCHAR(32) DEFAULT NULL COMMENT 'ChatRole',
    `device_id` VARCHAR(32) DEFAULT NULL COMMENT 'DeviceNumber',
    `message_count` INT COMMENT 'InformationSummary',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DialogueHistoryTable';

-- Dialogue Information Sheet
DROP TABLE IF EXISTS `ai_chat_message`;
CREATE TABLE `ai_chat_message` (
    `id` VARCHAR(32) NOT NULL COMMENT 'DialogueRecordUnique identifier',
    `user_id` BIGINT COMMENT 'UserUnique identifier',
    `chat_id` VARCHAR(64) COMMENT 'DialogueHistory ID',
    `role` ENUM('user', 'assistant') COMMENT 'Role（UserOr assistant.）',
    `content` TEXT COMMENT 'DialogueContent',
    `prompt_tokens` INT UNSIGNED DEFAULT 0 COMMENT 'Knots',
    `total_tokens` INT UNSIGNED DEFAULT 0 COMMENT 'Total tokens',
    `completion_tokens` INT UNSIGNED DEFAULT 0 COMMENT 'Completed tokens',
    `prompt_ms` INT UNSIGNED DEFAULT 0 COMMENT 'Time-consuming hint（milligramSecond）',
    `total_ms` INT UNSIGNED DEFAULT 0 COMMENT 'Total time-consuming（milligramSecond）',
    `completion_ms` INT UNSIGNED DEFAULT 0 COMMENT 'Time-consuming completion（milligramSecond）',
    `creator` BIGINT COMMENT 'Creator',
    `create_date` DATETIME COMMENT 'Created at',
    `updater` BIGINT COMMENT 'UpdateWho',
    `update_date` DATETIME COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    INDEX `idx_ai_chat_message_user_id_chat_id_role` (`user_id`, `chat_id`) COMMENT 'User ID、ChatSession ID andRoleJoint Index，For quick search dialogueRecord',
    INDEX `idx_ai_chat_message_created_at` (`create_date`) COMMENT 'Created atStore it under，To PressTimeSortOr retrieving dialogue.Record'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DialogueInformationTable';
