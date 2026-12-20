-- Add Chat Record Configuration Field
ALTER TABLE `ai_agent`
ADD COLUMN `chat_history_conf` tinyint NOT NULL DEFAULT 0 COMMENT 'Chat historyConfiguration（0Do not record 1OnlyRecord text 2Record textAnd voice.）' AFTER `system_prompt`;

ALTER TABLE `ai_agent_template`
ADD COLUMN `chat_history_conf` tinyint NOT NULL DEFAULT 0 COMMENT 'Chat historyConfiguration（0Do not record 1OnlyRecord text 2Record textAnd voice.）' AFTER `system_prompt`;
