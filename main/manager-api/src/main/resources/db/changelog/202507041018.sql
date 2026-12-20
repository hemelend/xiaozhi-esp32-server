DROP TABLE IF EXISTS ai_agent_voice_print;
create table ai_agent_voice_print (
  id varchar(32) NOT NULL COMMENT 'VoiceprintID',
  agent_id varchar(32)  NOT NULL COMMENT 'AssociatedAgentID',
  source_name varchar(50)  NOT NULL COMMENT 'VoiceprintSource.Name',
  introduce varchar(200) COMMENT 'DescriptionVoiceprintThe source.',
  create_date DATETIME COMMENT 'Created at',
  creator bigint COMMENT 'Creator',
  update_date DATETIME COMMENT 'UpdateTime',
  updater bigint COMMENT 'UpdateWho',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AgentVoiceprintTable'
