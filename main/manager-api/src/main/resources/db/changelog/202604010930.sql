-- Modify memory model name

UPDATE `ai_model_config` SET `model_name` = 'LocalShort-term memory（Summarizing memory）' WHERE `id` = 'Memory_mem_local_short';
UPDATE `ai_model_provider` SET `name` = 'LocalShort-term memory（Summarizing memory）' WHERE `id` = 'SYSTEM_Memory_mem_local_short';

UPDATE `ai_model_config` SET `model_name` = 'Report onlyChat history（Do Not Summarize Memory）' WHERE `id` = 'Memory_mem_report_only';
UPDATE `ai_model_provider` SET `name` = 'Report onlyChat history（Do Not Summarize Memory）' WHERE `id` = 'SYSTEM_Memory_mem_report_only';
