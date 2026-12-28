-- liquibase formatted sql

-- changeset xiaozhi:202512041515
CREATE TABLE ai_agent_context_provider (
    id VARCHAR(32) NOT NULL COMMENT 'Primary key',
    agent_id VARCHAR(32) NOT NULL COMMENT 'AgentID',
    context_providers JSON COMMENT 'Context SourceConfiguration',
    creator BIGINT COMMENT 'Creator',
    created_at DATETIME COMMENT 'Created at',
    updater BIGINT COMMENT 'UpdateWho',
    updated_at DATETIME COMMENT 'Updated at',
    PRIMARY KEY (id),
    INDEX idx_agent_id (agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentContext SourceConfigurationTable';
