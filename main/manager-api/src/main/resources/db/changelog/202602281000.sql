-- Tab
CREATE TABLE IF NOT EXISTS ai_agent_tag (
    id VARCHAR(32) NOT NULL COMMENT 'Primary key',
    tag_name VARCHAR(64) NOT NULL COMMENT 'Tag name',
    sort INT UNSIGNED DEFAULT 0 COMMENT 'Sort',
    creator BIGINT COMMENT 'Creator',
    created_at DATETIME COMMENT 'Created at',
    updater BIGINT COMMENT 'UpdateWho',
    updated_at DATETIME COMMENT 'Updated at',
    deleted TINYINT DEFAULT 0 COMMENT 'DeleteTags',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name (tag_name),
    INDEX idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentTagTable';

-- Smart Tag Association Table
CREATE TABLE IF NOT EXISTS ai_agent_tag_relation (
    id VARCHAR(32) NOT NULL COMMENT 'Primary key',
    agent_id VARCHAR(32) NOT NULL COMMENT 'AgentID',
    tag_id VARCHAR(32) NOT NULL COMMENT 'TagID',
    creator BIGINT COMMENT 'Creator',
    created_at DATETIME COMMENT 'Created at',
    updater BIGINT COMMENT 'UpdateWho',
    updated_at DATETIME COMMENT 'Updated at',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_tag (agent_id, tag_id),
    INDEX idx_agent_id (agent_id),
    INDEX idx_tag_id (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentTagAssociationTable';
