-- UpdateHuoshan bidirectional-streaming TTS provider Configuration，For distributed parameters readJSONDictionary Configuration
-- Will speech_rate, loudness_rate, pitch, emotion, emotion_scale The parameters are combined to audio_params, additions, mix_speaker Three.JSONDictionary

UPDATE `ai_model_provider`
SET `fields` = '[
  {"key": "ws_url", "type": "string", "label": "WebSocket URL"},
  {"key": "appid", "type": "string", "label": "Application ID"},
  {"key": "access_token", "type": "string", "label": "Access token"},
  {"key": "resource_id", "type": "string", "label": "Resource ID"},
  {"key": "speaker", "type": "string", "label": "Default voice"},
  {"key": "enable_ws_reuse", "type": "boolean", "label": "Enable WebSocket reuse", "default": true},
  {"key": "audio_params", "type": "dict", "label": "AudioOutputConfiguration"},
  {"key": "additions", "type": "dict", "label": "AdvancedTextProcessConfiguration"},
  {"key": "mix_speaker", "type": "dict", "label": "Mix ControlConfiguration"}
]'
WHERE `id` = 'SYSTEM_TTS_HSDSTTS';

-- Update existing configuration，Move old dispersed parameters to newJSONDictionary Structure
UPDATE `ai_model_config`
SET `config_json` = JSON_SET(
    `config_json`,
    '$.audio_params', JSON_OBJECT(
        'speech_rate', CAST(COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(`config_json`, '$.speech_rate')), ''), '0') AS SIGNED),
        'loudness_rate', CAST(COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(`config_json`, '$.loudness_rate')), ''), '0') AS SIGNED)
    ),
    '$.additions', JSON_OBJECT(
        'aigc_metadata', JSON_OBJECT(),
        'cache_config', JSON_OBJECT(),
        'post_process', JSON_OBJECT(
            'pitch', CAST(COALESCE(NULLIF(JSON_UNQUOTE(JSON_EXTRACT(`config_json`, '$.pitch')), ''), '0') AS SIGNED)
        )
    ),
    '$.mix_speaker', JSON_OBJECT()
)
WHERE `id` = 'TTS_HuoshanDoubleStreamTTS';

-- Remove old split-parts
UPDATE `ai_model_config`
SET `config_json` = JSON_REMOVE(
    `config_json`,
    '$.speech_rate',
    '$.loudness_rate',
    '$.pitch',
    '$.emotion',
    '$.emotion_scale'
)
WHERE `id` = 'TTS_HuoshanDoubleStreamTTS';

-- Update document links and notes
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.volcengine.com/docs/6561/1329505',
`remark` = 'Volcengine bidirectionalTTSconfiguration description：
1. Visits https://www.volcengine.com/ Register and open the volcanic engine account.
2. Visits https://console.volcengine.com/speech/service/10007 Open a big voice synthesis model.，Buy sound
3. Fetch at the bottom of the pageappidandaccess_token
4. ResourcesIDFixed as：volc.service_type.10029（Big model voice synthesis and mix）
5. Link reuse：OpenWebSocketConnection reuse，DefaulttrueReduce loss of links（Attention.：Free links when re-used while listening）

Detailed Parameter Document：https://www.volcengine.com/docs/6561/1329505
【audio_params】Audio Output Configuration - User can customise any audio parameters supported by the Additional Volcengine Engine
  - speech_rate: Speed(-50~100)，Default0
  - loudness_rate: Volume(-50~100)，Default0
  - emotion: Emotion type（Only partial sound support），Optional value：neutral、happy、sad、angry、fearful、disgusted、surprised
  - emotion_scale: Emotional strength(1~5)，Default4
  Example:：{"speech_rate": 10, "loudness_rate": 5, "emotion": "happy", "emotion_scale": 4}

【additions】Advanced Text Processing Configuration - User can customise any advanced parameters supported by the Add Volcengine Engine
  - post_process.pitch: Sound high(-12~12)，Default0
  - aigc_metadata: AIGCMetadata Configuration
  - cache_config: Cache Configuration
  Example:：{"post_process": {"pitch": 2}, "aigc_metadata": {}, "cache_config": {}}

【mix_speaker】Mixing Control Configuration - Multisound Mix（Only TTS 1.0）
  Example:：
    {"speakers": [
      {"source_speaker": "zh_male_bvlazysheep","mix_factor": 0.3},
      {"source_speaker": "BV120_streaming","mix_factor": 0.3},
      {"source_speaker": "zh_male_ahu_conversation_wvae_bigtts","mix_factor": 0.4}
    ]}

Attention.：
- Multi-emotional sound parameters（emotion、emotion_scale）Only partial sound support
- Related Audio List：https://www.volcengine.com/docs/6561/1257544
- Users can use volcanic engines.APIDocument adds more arguments to its own
- The mixer function is used mainly in soybean-bag speech synthesis models.1.0Sound，Need to usereq_params.speakerSet Ascustom_mix_bigtts
'
WHERE `id` = 'TTS_HuoshanDoubleStreamTTS';
