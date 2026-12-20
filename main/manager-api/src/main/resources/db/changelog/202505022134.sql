-- Initialise Smart Chat Record
DROP TABLE IF EXISTS ai_chat_history;
DROP TABLE IF EXISTS ai_chat_message;
DROP TABLE IF EXISTS ai_agent_chat_history;
CREATE TABLE ai_agent_chat_history
(
    id          BIGINT AUTO_INCREMENT COMMENT 'Primary keyID' PRIMARY KEY,
    mac_address VARCHAR(50) COMMENT 'MACAddress',
    agent_id VARCHAR(32) COMMENT 'Agentid',
    session_id  VARCHAR(50) COMMENT 'Session ID',
    chat_type   TINYINT(3) COMMENT 'MessageType: 1-User, 2-Agent',
    content     VARCHAR(1024) COMMENT 'ChatContent',
    audio_id    VARCHAR(32) COMMENT 'AudioID',
    created_at  DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3) NOT NULL COMMENT 'Created at',
    updated_at  DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3) NOT NULL ON UPDATE CURRENT_TIMESTAMP(3) COMMENT 'Updated at',
    INDEX idx_ai_agent_chat_history_mac (mac_address),
    INDEX idx_ai_agent_chat_history_session_id (session_id),
    INDEX idx_ai_agent_chat_history_agent_id (agent_id),
    INDEX idx_ai_agent_chat_history_agent_session_created (agent_id, session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT 'AgentChat historyTable';

DROP TABLE IF EXISTS ai_agent_chat_audio;
CREATE TABLE ai_agent_chat_audio
(
    id          VARCHAR(32) COMMENT 'Primary keyID' PRIMARY KEY,
    audio       LONGBLOB COMMENT 'AudioopusData'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT 'AgentChatAudio dataTable';
