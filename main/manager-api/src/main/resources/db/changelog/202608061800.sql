UPDATE `ai_model_config`
SET `config_json` = JSON_SET(`config_json`, '$.model_name', 'doubao-seed-2-0-lite-260215')
WHERE `id` = 'LLM_DoubaoLLM'
  AND JSON_UNQUOTE(JSON_EXTRACT(`config_json`, '$.model_name')) IN (
    'doubao-1-5-pro-32k-250115'
  );

UPDATE `ai_model_config`
SET `remark` = REPLACE(
    REPLACE(
        `remark`,
        'OpenDoubao-1.5-proService',
        'Open Doubao-Seed-2.0-Lite Service'
    ),
    'CurrentRecommendeddoubao-1-5-pro-32k-250115',
    'CurrentRecommended doubao-seed-2-0-lite-260215'
)
WHERE `id` = 'LLM_DoubaoLLM'
  AND (
    `remark` LIKE '%Doubao-1.5-pro%'
    OR `remark` LIKE '%doubao-1-5-pro-32k-250115%'
  );
