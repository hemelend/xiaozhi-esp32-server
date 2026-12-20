-- Increaseserver.ota，For ConfigurationotaAddress

delete from `sys_params` where id = 100;
delete from `sys_params` where id = 101;

delete from `sys_params` where id = 106;
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (106, 'server.websocket', 'null', 'string', 1, 'websocketAddress，Multiple uses;Separate');

delete from `sys_params` where id = 107;
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (107, 'server.ota', 'null', 'string', 1, 'otaAddress');


-- Add Solidware Info Sheet
CREATE TABLE IF NOT EXISTS `ai_ota` (
  `id` varchar(32) NOT NULL COMMENT 'ID',
  `firmware_name` varchar(100) DEFAULT NULL COMMENT 'Firmware name',
  `type` varchar(50) DEFAULT NULL COMMENT 'FirmwareType',
  `version` varchar(50) DEFAULT NULL COMMENT 'Version',
  `size` bigint DEFAULT NULL COMMENT 'File size(Bytes)',
  `remark` varchar(500) DEFAULT NULL COMMENT 'Remarks/Description',
  `firmware_path` varchar(255) DEFAULT NULL COMMENT 'FirmwarePath',
  `sort` int unsigned DEFAULT '0' COMMENT 'Sort',
  `updater` bigint DEFAULT NULL COMMENT 'UpdateWho',
  `update_date` datetime DEFAULT NULL COMMENT 'Updated at',
  `creator` bigint DEFAULT NULL COMMENT 'Creator',
  `create_date` datetime DEFAULT NULL COMMENT 'Created at',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Firmware informationTable';

update ai_device set auto_update = 1;
