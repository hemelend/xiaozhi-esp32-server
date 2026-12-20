-- Add a small model to the smart chartIDFields
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_agent' AND COLUMN_NAME = 'slm_model_id');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE `ai_agent` ADD COLUMN `slm_model_id` VARCHAR(255) NULL COMMENT ''SmallModelID'' AFTER `llm_model_id`', 'SELECT ''Column slm_model_id already exists'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Create Chat Title Table
DROP TABLE IF EXISTS `ai_agent_chat_title`;
CREATE TABLE `ai_agent_chat_title` (
    `id` VARCHAR(32) NOT NULL COMMENT 'Primary keyID',
    `session_id` VARCHAR(255) NOT NULL COMMENT 'Session ID',
    `title` VARCHAR(255) DEFAULT NULL COMMENT 'ChatTitle',
    `created_at` DATETIME DEFAULT NULL COMMENT 'Created at',
    `updated_at` DATETIME DEFAULT NULL COMMENT 'Updated at',
    PRIMARY KEY (`id`),
    KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentChatTitleTable';
