-- Update existing get_news_from_newsnow Plugin Configuration
UPDATE ai_model_provider
SET fields = JSON_ARRAY(
    JSON_OBJECT(
        'key', 'url',
        'type', 'string',
        'label', 'API address',
        'default', 'https://newsnow.busiyi.world/api/s?id='
    ),
    JSON_OBJECT(
        'key', 'news_sources',
        'type', 'string',
        'label', 'News sourcesConfiguration',
        'default', 'News.;BaiduHot search.;Associated Press'
    )
)
WHERE provider_code = 'get_news_from_newsnow'
AND model_type = 'Plugin';
