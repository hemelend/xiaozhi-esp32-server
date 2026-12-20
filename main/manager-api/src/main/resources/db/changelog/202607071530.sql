-- liquibase formatted sql

-- changeset tykechen:202607071530
CREATE TABLE IF NOT EXISTS `ai_agent_snapshot` (
    `id` VARCHAR(32) NOT NULL COMMENT 'PhotoID',
    `agent_id` VARCHAR(32) NOT NULL COMMENT 'AgentID',
    `user_id` BIGINT DEFAULT NULL COMMENT 'Belongs toUser ID',
    `version_no` INT UNSIGNED NOT NULL COMMENT 'Version',
    `snapshot_data` JSON NOT NULL DEFAULT (JSON_OBJECT()) COMMENT 'PhotoData',
    `changed_fields` JSON DEFAULT NULL COMMENT 'ChangeField',
    `source` VARCHAR(32) DEFAULT 'config' COMMENT 'Source',
    `restore_from_snapshot_id` VARCHAR(32) DEFAULT NULL COMMENT 'Resume Source SnapshotID',
    `restore_from_version_no` INT UNSIGNED DEFAULT NULL COMMENT 'Recovery SourceVersion',
    `creator` BIGINT DEFAULT NULL COMMENT 'Creator',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Created at',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_agent_version` (`agent_id`, `version_no`),
    INDEX `idx_agent_created_at` (`agent_id`, `created_at`),
    INDEX `idx_snapshot_user_created_at` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentConfigurationPhotoTable';
