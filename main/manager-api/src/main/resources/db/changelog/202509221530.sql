-- AddSM2Key parameters for the NGC
-- For Server EndSM2Encryption

-- AddSM2Key Parameters
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES
(120, 'server.public_key', '', 'string', 1, 'ServiceDeviceSM2Public key'),
(121, 'server.private_key', '', 'string', 1, 'ServiceDeviceSM2Private key');
