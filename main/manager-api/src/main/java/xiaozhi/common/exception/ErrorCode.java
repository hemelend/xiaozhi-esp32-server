package xiaozhi.common.exception;

/**
 * Error codes consist of five digits: the first two identify the module, and the last
 * three identify the business operation.
 * <p>
 * For example, 10001 means module 10 and business code 001.
 * </p>
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public interface ErrorCode {
    int INTERNAL_SERVER_ERROR = 500;
    int UNAUTHORIZED = 401;
    int FORBIDDEN = 403;

    int NOT_NULL = 10001;
    int DB_RECORD_EXISTS = 10002;
    int PARAMS_GET_ERROR = 10003;
    int ACCOUNT_PASSWORD_ERROR = 10004;
    int ACCOUNT_DISABLE = 10005;
    int IDENTIFIER_NOT_NULL = 10006;
    int CAPTCHA_ERROR = 10007;
    int PHONE_NOT_NULL = 10008;
    int PASSWORD_ERROR = 10009;

    int SUPERIOR_DEPT_ERROR = 10011;
    int SUPERIOR_MENU_ERROR = 10012;
    int DATA_SCOPE_PARAMS_ERROR = 10013;
    int DEPT_SUB_DELETE_ERROR = 10014;
    int DEPT_USER_DELETE_ERROR = 10015;

    int UPLOAD_FILE_EMPTY = 10019;
    int TOKEN_NOT_EMPTY = 10020;
    int TOKEN_INVALID = 10021;
    int ACCOUNT_LOCK = 10022;

    int OSS_UPLOAD_FILE_ERROR = 10024;

    int REDIS_ERROR = 10027;
    int JOB_ERROR = 10028;
    int INVALID_SYMBOL = 10029;
    int PASSWORD_LENGTH_ERROR = 10030;
    int PASSWORD_WEAK_ERROR = 10031;
    int DEL_MYSELF_ERROR = 10032;
    int DEVICE_CAPTCHA_ERROR = 10033;

    // Parameter validation error codes.
    int PARAM_VALUE_NULL = 10034;
    int PARAM_TYPE_NULL = 10035;
    int PARAM_TYPE_INVALID = 10036;
    int PARAM_NUMBER_INVALID = 10037;
    int PARAM_BOOLEAN_INVALID = 10038;
    int PARAM_ARRAY_INVALID = 10039;
    int PARAM_JSON_INVALID = 10040;

    int OTA_DEVICE_NOT_FOUND = 10041;
    int OTA_DEVICE_NEED_BIND = 10042;

    // New error codes.
    int DELETE_DATA_FAILED = 10043;
    int USER_NOT_LOGIN = 10044;
    int WEB_SOCKET_CONNECT_FAILED = 10045;
    int VOICE_PRINT_SAVE_ERROR = 10046;
    int TODAY_SMS_LIMIT_REACHED = 10047;
    int OLD_PASSWORD_ERROR = 10048;
    int INVALID_LLM_TYPE = 10049;
    int TOKEN_GENERATE_ERROR = 10050;
    int RESOURCE_NOT_FOUND = 10051;

    // New error codes.
    int DEFAULT_AGENT_NOT_FOUND = 10052;
    int AGENT_NOT_FOUND = 10053;
    int VOICEPRINT_API_NOT_CONFIGURED = 10054;
    int SMS_SEND_FAILED = 10055;
    int SMS_CONNECTION_FAILED = 10056;
    int AGENT_VOICEPRINT_CREATE_FAILED = 10057;
    int AGENT_VOICEPRINT_UPDATE_FAILED = 10058;
    int AGENT_VOICEPRINT_DELETE_FAILED = 10059;
    int SMS_SEND_TOO_FREQUENTLY = 10060;
    int ACTIVATION_CODE_EMPTY = 10061;
    int ACTIVATION_CODE_ERROR = 10062;
    int DEVICE_ALREADY_ACTIVATED = 10063;
    // Default model deletion error.
    int DEFAULT_MODEL_DELETE_ERROR = 10064;
    // Login error codes.
    int ADD_DATA_FAILED = 10065; // New Data Failed
    int UPDATE_DATA_FAILED = 10066; // Failed to modify data
    int SMS_CAPTCHA_ERROR = 10067; // SMS Authentication Code Error
    int MOBILE_REGISTER_DISABLED = 10068; // Unable to register mobile phone
    int USERNAME_NOT_PHONE = 10069; // It's not a cell phone number.
    int PHONE_ALREADY_REGISTERED = 10070; // Cell phone number registered.
    int PHONE_NOT_REGISTERED = 10071; // Cell phone number not registered
    int USER_REGISTER_DISABLED = 10072; // User registration is not allowed
    int RETRIEVE_PASSWORD_DISABLED = 10073; // Unenabled to retrieve password
    int PHONE_FORMAT_ERROR = 10074; // The cell phone number is incorrect.
    int SMS_CODE_ERROR = 10075; // Phone authentication code error

    // Dictionary type error codes.
    int DICT_TYPE_NOT_EXIST = 10076; // Dictionary type does not exist
    int DICT_TYPE_DUPLICATE = 10077; // Duplicate dictionary type encoding

    // Resource processing error codes.
    int RESOURCE_READ_ERROR = 10078; // Reading resource failed

    // Agent error codes.
    int LLM_INTENT_PARAMS_MISMATCH = 10079; // LLMLarge models andIntentIntentional recognition,Select Parameters Not Match

    // Voiceprint error codes.
    int VOICEPRINT_ALREADY_REGISTERED = 10080; // This voice print is registered.
    int VOICEPRINT_DELETE_ERROR = 10081; // There was an error deleting the soundprint
    int VOICEPRINT_UPDATE_NOT_ALLOWED = 10082; // Soundprint modified not permitted,Sound registered
    int VOICEPRINT_UPDATE_ADMIN_ERROR = 10083; // Modified soundprint error,Please contact the administrator.
    int VOICEPRINT_API_URI_ERROR = 10084; // Voiceline interface address error
    int VOICEPRINT_AUDIO_NOT_BELONG_AGENT = 10085; // Audio data is not an intelligent body
    int VOICEPRINT_AUDIO_EMPTY = 10086; // Audio data is empty
    int VOICEPRINT_REGISTER_REQUEST_ERROR = 10087; // Acoustic Save Request Failed
    int VOICEPRINT_REGISTER_PROCESS_ERROR = 10088; // Soundprint saving failed
    int VOICEPRINT_UNREGISTER_REQUEST_ERROR = 10089; // Voiceprint cancellation request failed
    int VOICEPRINT_UNREGISTER_PROCESS_ERROR = 10090; // Soundprinting failed
    int VOICEPRINT_IDENTIFY_REQUEST_ERROR = 10091; // Soundprint recognition request failed

    int LLM_NOT_EXIST = 10092; // settingsLLMdoes not exist
    int MODEL_REFERENCED_BY_AGENT = 10093; // The model configuration has been referenced by the smart body,Unable to delete
    int LLM_REFERENCED_BY_INTENT = 10094; // TheLLMModels are intended to recognize configuration references,Unable to delete

    // Server management error codes.
    int INVALID_SERVER_ACTION = 10095; // Invalid service-end operation
    int SERVER_WEBSOCKET_NOT_CONFIGURED = 10096; // UnconfiguredWebSocketAddress
    int TARGET_WEBSOCKET_NOT_EXIST = 10097; // ObjectiveWebSocketAddress does not exist

    // Parameter validation error codes.
    int WEBSOCKET_URLS_EMPTY = 10098; // WebSocketAddress list cannot be empty
    int WEBSOCKET_URL_LOCALHOST = 10099; // WebSocketAddress not availablelocalhostor127.0.0.1
    int WEBSOCKET_URL_FORMAT_ERROR = 10100; // WebSocketAddress format incorrect
    int WEBSOCKET_CONNECTION_FAILED = 10101; // WebSocketConnection test failed
    int OTA_URL_EMPTY = 10102; // OTAAddress cannot be empty
    int OTA_URL_LOCALHOST = 10103; // OTAAddress not availablelocalhostor127.0.0.1
    int OTA_URL_PROTOCOL_ERROR = 10104; // OTAThe address must behttporhttpsStart
    int OTA_URL_FORMAT_ERROR = 10105; // OTAThe address must be/ota/End
    int OTA_INTERFACE_ACCESS_FAILED = 10106; // OTAInterface access failed
    int OTA_INTERFACE_FORMAT_ERROR = 10107; // OTAThe interface returns an incorrect content format
    int OTA_INTERFACE_VALIDATION_FAILED = 10108; // OTAInterface validation failed
    int MCP_URL_EMPTY = 10109; // MCPAddress cannot be empty
    int MCP_URL_LOCALHOST = 10110; // MCPAddress not availablelocalhostor127.0.0.1
    int MCP_URL_INVALID = 10111; // It's not true.MCPAddress
    int MCP_INTERFACE_ACCESS_FAILED = 10112; // MCPInterface access failed
    int MCP_INTERFACE_FORMAT_ERROR = 10113; // MCPThe interface returns an incorrect content format
    int MCP_INTERFACE_VALIDATION_FAILED = 10114; // MCPInterface validation failed
    int VOICEPRINT_URL_EMPTY = 10115; // Sound interface address not empty
    int VOICEPRINT_URL_LOCALHOST = 10116; // Acoustic interface address not availablelocalhostor127.0.0.1
    int VOICEPRINT_URL_INVALID = 10117; // Not the correct voice interface address
    int VOICEPRINT_URL_PROTOCOL_ERROR = 10118; // The voice interface address must be madehttporhttpsStart
    int VOICEPRINT_INTERFACE_ACCESS_FAILED = 10119; // Sound interface access failed
    int VOICEPRINT_INTERFACE_FORMAT_ERROR = 10120; // Acoustic interface returned incorrect content format
    int VOICEPRINT_INTERFACE_VALIDATION_FAILED = 10121; // Acoustic interface authentication failed
    int MQTT_SECRET_EMPTY = 10122; // mqttKey cannot be empty
    int MQTT_SECRET_LENGTH_INSECURE = 10123; // mqttKey Length Unsafe
    int MQTT_SECRET_CHARACTER_INSECURE = 10124; // mqttKey must contain both case letters
    int MQTT_SECRET_WEAK_PASSWORD = 10125; // mqttKey contains weak password
    int DICT_LABEL_DUPLICATE = 10128; // Duplicate dictionary labels
    int SM2_KEY_NOT_CONFIGURED = 10129; // SM2Key not configured
    int SM2_DECRYPT_ERROR = 10130; // SM2Decrypt failed
    int MODEL_TYPE_PROVIDE_CODE_NOT_NULL = 10131; // modelTypeandprovideCodeCan't be empty.

    // Chat-history error codes.
    int CHAT_HISTORY_NO_PERMISSION = 10132; // Could not close temporary folder: %s
    int CHAT_HISTORY_SESSION_ID_NOT_NULL = 10133; // SessionIDCan't be empty.
    int CHAT_HISTORY_AGENT_ID_NOT_NULL = 10134; // SmartIDCan't be empty.
    int CHAT_HISTORY_DOWNLOAD_FAILED = 10135; // Chat Record Download Failed
    int DOWNLOAD_LINK_EXPIRED = 10136; // Download links expired or invalid
    int DOWNLOAD_LINK_INVALID = 10137; // Download Link Invalid
    int CHAT_ROLE_USER = 10138; // User Role
    int CHAT_ROLE_AGENT = 10139; // Smart character

    // Voice cloning error codes.
    int VOICE_CLONE_AUDIO_EMPTY = 10140; // Audio file cannot be empty
    int VOICE_CLONE_NOT_AUDIO_FILE = 10141; // Audio files only supported
    int VOICE_CLONE_AUDIO_TOO_LARGE = 10142; // Audio file size cannot exceed10MB
    int VOICE_CLONE_UPLOAD_FAILED = 10143; // Upload failed
    int VOICE_CLONE_RECORD_NOT_EXIST = 10144; // Sound cloning records do not exist
    int VOICE_RESOURCE_INFO_EMPTY = 10145; // Sound resource information cannot be empty
    int VOICE_RESOURCE_PLATFORM_NAME_EMPTY = 10146; // Platform name cannot be empty
    int VOICE_RESOURCE_ID_EMPTY = 10147; // SoundIDCan't be empty.
    int VOICE_RESOURCE_ACCOUNT_EMPTY = 10148; // It's not empty.
    int VOICE_RESOURCE_DELETE_ID_EMPTY = 10149; // Deleted Audio ResourcesIDCan't be empty.
    int VOICE_RESOURCE_NO_PERMISSION = 10150; // You do not have permission to operate the record
    int VOICE_CLONE_AUDIO_NOT_UPLOADED = 10151; // Please upload audio files first
    int VOICE_CLONE_MODEL_CONFIG_NOT_FOUND = 10152; // Model configuration not found
    int VOICE_CLONE_MODEL_TYPE_NOT_FOUND = 10153; // Model type not found
    int VOICE_CLONE_TRAINING_FAILED = 10154; // Training failed
    int VOICE_CLONE_HUOSHAN_CONFIG_MISSING = 10155; // Volcanic engines lacking configuration
    int VOICE_CLONE_RESPONSE_FORMAT_ERROR = 10156; // Response format error
    int VOICE_CLONE_REQUEST_FAILED = 10157; // Request failed
    int VOICE_CLONE_PREFIX = 10158; // Renumber sound prefix
    int VOICE_ID_ALREADY_EXISTS = 10159; // SoundIDExists
    int VOICE_CLONE_HUOSHAN_VOICE_ID_ERROR = 10160; // Volcanic engine soundIDFormat error

    // Device error codes.
    int MAC_ADDRESS_ALREADY_EXISTS = 10161; // MacChile
    // Model error codes.
    int MODEL_PROVIDER_NOT_EXIST = 10162; // The supplier does not exist.

    // Knowledge-base error codes.
    int Knowledge_Base_RECORD_NOT_EXISTS = 10163; // Knowledge base records do not exist
    int RAG_CONFIG_NOT_FOUND = 10164; // RAGConfigure Not Found
    int RAG_CONFIG_TYPE_ERROR = 10165; // RAGProfile type error
    int RAG_DEFAULT_CONFIG_NOT_FOUND = 10166; // DefaultRAGConfigure Not Found
    int RAG_API_ERROR = 10167; // RAGCall Failed
    int UPLOAD_FILE_ERROR = 10168; // Failed to upload file
    int NO_PERMISSION = 10169; // No Permissions
    int KNOWLEDGE_BASE_NAME_EXISTS = 10170; // A knowledge base with the same name already exists
    int RAG_API_ERROR_URL_NULL = 10171; // RAGConfigurebase_urlempty,Please complete the configuration.
    int RAG_API_ERROR_API_KEY_NULL = 10172; // RAGConfigureapi_keyempty,Please complete the configuration.
    int RAG_API_ERROR_API_KEY_INVALID = 10173; // RAGConfigureapi_keyInclude Placeholder,Please replace with the actualAPIKey
    int RAG_API_ERROR_URL_INVALID = 10174; // RAGConfigurebase_urlMalformed format,Check if the protocol is correct.
    int RAG_DATASET_ID_NOT_NULL = 10176; // RAGConfiguredataset_idCan't be empty.
    int RAG_MODEL_ID_NOT_NULL = 10177; // RAGConfiguremodel_idCan't be empty.
    int RAG_DATASET_ID_AND_MODEL_ID_NOT_NULL = 10178; // RAGConfiguredataset_idandmodel_idCan't be empty.
    int RAG_FILE_NAME_NOT_NULL = 10179; // File name cannot be empty
    int RAG_FILE_CONTENT_EMPTY = 10180; // File content cannot be empty

    // Additional device error codes.
    int MCA_NOT_NULL = 10175; // macAddress cannot be empty

    // Additional voice cloning error codes.
    int VOICE_CLONE_NAME_NOT_NULL = 10181; // Sound clone name cannot be empty
    int VOICE_CLONE_AUDIO_NOT_FOUND = 10182; // Sound clone does not exist

    // Additional agent template error codes.
    int AGENT_TEMPLATE_NOT_FOUND = 10183; // Default smart body not found

    // Knowledge-base adapter error codes.
    int RAG_ADAPTER_TYPE_NOT_SUPPORTED = 10184; // Unsupported adaptor type
    int RAG_CONFIG_VALIDATION_FAILED = 10185; // RAGConfigure validation failed
    int RAG_ADAPTER_CREATION_FAILED = 10186; // Adaptor Creation Failed
    int RAG_ADAPTER_INIT_FAILED = 10187; // Initialisation of adaptor failed
    int RAG_ADAPTER_CONNECTION_FAILED = 10188; // Adaptor connection test failed
    int RAG_ADAPTER_OPERATION_FAILED = 10189; // Adaptor operation failed
    int RAG_ADAPTER_NOT_FOUND = 10190; // Adaptor not found
    int RAG_ADAPTER_CACHE_ERROR = 10191; // Adaptor Cache Error
    int RAG_ADAPTER_TYPE_NOT_FOUND = 10192; // No adaptor type found

    // Device tool error codes.
    int DEVICE_ID_NOT_NULL = 10193; // EquipmentIDCan't be empty.
    int DEVICE_NOT_EXIST = 10194; // Device does not exist
    int OTA_UPLOAD_COUNT_EXCEED = 10195; // OTAUploaded beyond limit

    // Agent tag error codes.
    int AGENT_TAG_NAME_DUPLICATE = 10196; // Tag name already exists
    int AGENT_TAG_NAME_EMPTY = 10197; // Tab name cannot be empty
    int AGENT_TAG_NOT_EXIST = 10198; // Tab does not exist

    int RAG_DOCUMENT_PARSING_DELETE_ERROR = 10199; // Document parsing,Ban Delete

    // Agent MCP error codes.
    int MCP_ACCESS_POINT_ADDRESS_NO_PERMISSION = 10200; // No access to the smart bodyMCPAccess Point Address
    int MCP_ACCESS_POINT_ADDRESS_NOT_CONFIGURED = 10201; // Please contact the administrator to enter the parameter management configuration.mcpAccess Point Address
    int MCP_ACCESS_POINT_TOOLS_LIST_NO_PERMISSION = 10202; // No access to the smart bodyMCPTool List

    // 替换词相关错误码
    int CORRECT_WORD_FILE_NAME_EXISTS = 10203; // 文件名已存在
    int FILE_SIZE_OVER_LIMIT = 10204; // 文件大小超过限制
    int PARAM_VALIDATE_FAILED = 10205; // 参数校验失败（数量超限、文档归属无法确认）
}
