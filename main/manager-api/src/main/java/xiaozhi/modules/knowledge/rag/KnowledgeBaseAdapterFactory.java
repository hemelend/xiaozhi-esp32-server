package xiaozhi.modules.knowledge.rag;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import lombok.extern.slf4j.Slf4j;
import xiaozhi.common.exception.ErrorCode;
import xiaozhi.common.exception.RenException;

/**
 * Factory for knowledge-base adapters.
 * Creates and manages API adapters for different knowledge-base types.
 */
@Slf4j
public class KnowledgeBaseAdapterFactory {

    // Map of registered adapter types.
    private static final Map<String, Class<? extends KnowledgeBaseAdapter>> adapterRegistry = new HashMap<>();

    // Cache of adapter instances.
    private static final Map<String, KnowledgeBaseAdapter> adapterCache = new ConcurrentHashMap<>();

    // Maximum number of cached instances to prevent memory leaks (Issue 9).
    private static final int MAX_CACHE_SIZE = 50;

    static {
        // Register built-in adapter types.
        registerAdapter("ragflow", xiaozhi.modules.knowledge.rag.impl.RAGFlowAdapter.class);
        // Register additional adapter types here.
    }

    /**
     * Register a new adapter type.
     *
     * @param adapterType  Adapter type identifier.
     * @param adapterClass Adapter class.
     */
    public static void registerAdapter(String adapterType, Class<? extends KnowledgeBaseAdapter> adapterClass) {
        if (adapterRegistry.containsKey(adapterType)) {
            log.warn("AdapterType '{}' Already existsWillisoverrides", adapterType);
        }
        adapterRegistry.put(adapterType, adapterClass);
        log.info("RegistrationAdapterType: {} -> {}", adapterType, adapterClass.getSimpleName());
    }

    /**
     * Get an adapter instance.
     *
     * @param adapterType Adapter type.
     * @param config      Configuration parameters.
     * @return An adapter instance.
     */
    public static KnowledgeBaseAdapter getAdapter(String adapterType, Map<String, Object> config) {
        String cacheKey = buildCacheKey(adapterType, config);

        // Check whether an instance is already cached.
        if (adapterCache.containsKey(cacheKey)) {
            log.debug("fromCacheGetAdapterExamples: {}", cacheKey);
            return adapterCache.get(cacheKey);
        }

        // Create a new adapter instance.
        KnowledgeBaseAdapter adapter = createAdapter(adapterType, config);

        // Cache the adapter instance, checking the capacity limit.
        if (adapterCache.size() >= MAX_CACHE_SIZE) {
            log.warn("AdapterCacheAlreadyReaching the ceiling ({})Execute memory protection clearance", MAX_CACHE_SIZE);
            // Simple approach: clear the cache; an LRU strategy is recommended in production.
            adapterCache.clear();
        }

        adapterCache.put(cacheKey, adapter);
        log.info("CreateCacheAdapterExamples: {}", cacheKey);

        return adapter;
    }

    /**
     * Get an adapter instance without configuration.
     *
     * @param adapterType Adapter type.
     * @return An adapter instance.
     */
    public static KnowledgeBaseAdapter getAdapter(String adapterType) {
        return getAdapter(adapterType, null);
    }

    /**
     * Get all registered adapter types.
     *
     * @return The set of adapter types.
     */
    public static Set<String> getRegisteredAdapterTypes() {
        return adapterRegistry.keySet();
    }

    /**
     * Check whether an adapter type is registered.
     *
     * @param adapterType Adapter type.
     * @return Whether the type is registered.
     */
    public static boolean isAdapterTypeRegistered(String adapterType) {
        return adapterRegistry.containsKey(adapterType);
    }

    /**
     * Clear the adapter cache.
     */
    public static void clearCache() {
        int cacheSize = adapterCache.size();
        adapterCache.clear();
        log.info("ClearAdapterCache Collective Clear {} An example", cacheSize);
    }

    /**
     * Remove the cache entry for a specific adapter type.
     *
     * @param adapterType Adapter type.
     */
    public static void removeCacheByType(String adapterType) {
        int removedCount = 0;
        for (String cacheKey : adapterCache.keySet()) {
            if (cacheKey.startsWith(adapterType + "@")) {
                adapterCache.remove(cacheKey);
                removedCount++;
            }
        }
        log.info("RemoveAdapterType '{}'   Cache Group Remove {} An example", adapterType, removedCount);
    }

    /**
     * Get adapter factory status information.
     *
     * @return Status information.
     */
    public static Map<String, Object> getFactoryStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("registeredAdapterTypes", adapterRegistry.keySet());
        status.put("cachedAdaptercount", adapterCache.size());
        status.put("cachekeywords", adapterCache.keySet());
        return status;
    }

    /**
     * Create an adapter instance.
     *
     * @param adapterType Adapter type.
     * @param config      Configuration parameters.
     * @return An adapter instance.
     */
    private static KnowledgeBaseAdapter createAdapter(String adapterType, Map<String, Object> config) {
        if (!adapterRegistry.containsKey(adapterType)) {
            throw new RenException(ErrorCode.RAG_ADAPTER_TYPE_NOT_SUPPORTED,
                    "Unsupported adapter type: " + adapterType);
        }

        try {
            Class<? extends KnowledgeBaseAdapter> adapterClass = adapterRegistry.get(adapterType);
            KnowledgeBaseAdapter adapter = adapterClass.getDeclaredConstructor().newInstance();

            // Initialize the adapter.
            if (config != null) {
                adapter.initialize(config);

                // Validate the configuration.
                if (!adapter.validateConfig(config)) {
                    throw new RenException(ErrorCode.RAG_CONFIG_VALIDATION_FAILED,
                            "AdapterConfigurationValidation failed: " + adapterType);
                }
            }

            log.info("SuccessCreateAdapterExamples: {}", adapterType);
            return adapter;

        } catch (Exception e) {
            log.error("CreateAdapterExamplesFailed: {}", adapterType, e);
            throw new RenException(ErrorCode.RAG_ADAPTER_CREATION_FAILED,
                    "CreateAdapterFailed: " + adapterType + ", Error: " + e.getMessage());
        }
    }

    /**
     * Build the cache key.
     *
     * @param adapterType Adapter type.
     * @param config      Configuration parameters.
     * @return The cache key.
     */
    private static String buildCacheKey(String adapterType, Map<String, Object> config) {
        if (config == null || config.isEmpty()) {
            return adapterType + "@default";
        }

        // Generate the cache key from the configuration parameters.
        StringBuilder keyBuilder = new StringBuilder(adapterType + "@");

        // Include the configuration hash in the cache key.
        int configHash = config.hashCode();
        keyBuilder.append(configHash);

        return keyBuilder.toString();
    }
}
