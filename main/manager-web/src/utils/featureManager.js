// Feature configuration utility.
import Api from "@/apis/api";
import store from "@/store";

class FeatureManager {
    constructor() {
        this.defaultFeatures = {
            voiceprintRecognition: {
                name: 'feature.voiceprintRecognition.name',
                enabled: false,
                description: 'feature.voiceprintRecognition.description'
            },
            voiceClone: {
                name: 'feature.voiceClone.name',
                enabled: false,
                description: 'feature.voiceClone.description'
            },
            knowledgeBase: {
                name: 'feature.knowledgeBase.name',
                enabled: false,
                description: 'feature.knowledgeBase.description'
            },
            mcpAccessPoint: {
                name: 'feature.mcpAccessPoint.name',
                enabled: false,
                description: 'feature.mcpAccessPoint.description'
            },
            vad: {
                name: 'feature.vad.name',
                enabled: false,
                description: 'feature.vad.description'
            },
            asr: {
                name: 'feature.asr.name',
                enabled: false,
                description: 'feature.asr.description'
            },
            addressBook: {
                name: 'feature.addressBook.name',
                enabled: false,
                description: 'feature.addressBook.description'
            }
        };
        this.currentFeatures = { ...this.defaultFeatures };
        this.initialized = false;
        this.initPromise = null;
    }

    /**
     * Wait for initialization to complete.
     */
    async waitForInitialization() {
        if (!this.initPromise) {
            this.initPromise = this.init();
        }
        await this.initPromise;
        return this.initialized;
    }

    /**
     * Initialize feature configuration.
     */
    async init() {
        try {
            // Get the configuration from the pub-config endpoint.
            const config = await this.getConfigFromPubConfig();
            if (config) {
                this.currentFeatures = { ...config };
                this.initialized = true;
                return;
            }
        } catch (error) {
            console.warn('Failed to get configuration from the pub-config API:', error);
        }

        // Use the default configuration if the pub-config request fails.
        this.currentFeatures = { ...this.defaultFeatures };
        this.initialized = true;
    }

    /**
     * Update the config cache.
     */
    updateConfigCache(config) {
        store.commit('setPubConfig', config);
        localStorage.setItem('pubConfig', JSON.stringify(config));
    }

    /**
     * Get the configuration from the pub-config endpoint.
     */
    async getConfigFromPubConfig() {
        return new Promise((resolve) => {
            // Call the pub-config endpoint directly to get the configuration.
            Api.user.getPubConfig((result) => {
                // Check the structure of the response.
                if (result && result.status === 200) {
                    // Check whether there is a data field.
                    if (result.data) {
                        const configCache = result.data.data || {};
                        // Check whether there is a code field and use it if present.
                        if (result.data.code !== undefined) {
                            if (result.data.code === 0 && result.data.data && result.data.data.systemWebMenu) {
                                try {
                                    let config;
                                    if (typeof result.data.data.systemWebMenu === 'string') {
                                        // Parse the JSON if the value is a string.
                                        config = JSON.parse(result.data.data.systemWebMenu);
                                    } else {
                                        // Use the value directly if it is already an object.
                                        config = result.data.data.systemWebMenu;
                                    }

                                    // Check whether the configuration contains a features object.
                                    if (config && config.features) {
                                        // Ensure the knowledgeBase feature exists and is configured correctly.
                                        if (!config.features.knowledgeBase) {
                                            console.warn('The configuration is missing the knowledgeBase feature; merging default configuration');
                                            config.features = { ...this.defaultFeatures, ...config.features };
                                        }
                                        resolve(config.features);
                                    } else {
                                        console.warn('The configuration is missing the features object; using default configuration');
                                        resolve(this.defaultFeatures);
                                    }
                                    configCache.systemWebMenu = config;
                                } catch (error) {
                                    console.warn('Failed to process systemWebMenu configuration:', error);
                                    resolve(null);
                                }
                            } else {
                                console.warn('The API returned a non-zero code or missing required data; using default configuration');
                                resolve(null);
                            }
                        } else {
                            // If there is no code field, check systemWebMenu directly.
                            if (result.data && result.data.systemWebMenu) {
                                try {
                                    let config;
                                    if (typeof result.data.systemWebMenu === 'string') {
                                        // Parse the JSON if the value is a string.
                                        config = JSON.parse(result.data.systemWebMenu);
                                    } else {
                                        // Use the value directly if it is already an object.
                                        config = result.data.systemWebMenu;
                                    }

                                    // Check whether the configuration contains a features object.
                                    if (config && config.features) {
                                        // Ensure the knowledgeBase feature exists and is configured correctly.
                                        if (!config.features.knowledgeBase) {
                                            console.warn('The configuration is missing the knowledgeBase feature; merging default configuration');
                                            config.features = { ...this.defaultFeatures, ...config.features };
                                        }
                                        resolve(config.features);
                                    } else {
                                        console.warn('The configuration is missing the features object; using default configuration');
                                        resolve(this.defaultFeatures);
                                    }
                                    configCache.systemWebMenu = config;
                                } catch (error) {
                                    console.warn('Failed to process systemWebMenu configuration:', error);
                                    resolve(null);
                                }
                            } else {
                                console.warn('The API response is missing systemWebMenu data; using default configuration');
                                resolve(null);
                            }
                        }
                        this.updateConfigCache(configCache)
                    } else {
                        console.warn('The API response is missing the data field; using default configuration');
                        resolve(null);
                    }
                } else {
                    console.warn('The pub-config API call failed; using default configuration');
                    resolve(null);
                }
            });
        });
    }

    /**
     * Get the current configuration.
     */
    getCurrentConfig() {
        // Return the current in-memory configuration.
        return this.currentFeatures;
    }

    /**
     * Save the configuration to the backend API.
     */
    async saveConfig(config) {
        try {
            // Update the in-memory configuration.
            this.currentFeatures = { ...config };

            // Save asynchronously to the backend API.
            this.saveConfigToAPI(config).catch(error => {
                console.warn('Failed to save configuration to API:', error);
            }).finally(() => {
                this.init()
            });

            // Trigger a configuration-change event.
            window.dispatchEvent(new CustomEvent('featureConfigChanged', {
                detail: config
            }));
        } catch (error) {
            console.error('Failed to save feature configuration:', error);
        }
    }

    /**
     * Save the configuration to the backend API.
     */
    async saveConfigToAPI(config) {
        return new Promise((resolve) => {
            // Update the parameter using the known ID (600).
            Api.admin.updateParam(
                {
                    id: 600,
                    paramCode: 'system-web.menu',
                    paramValue: JSON.stringify({
                        features: config,
                        groups: {
                            featureManagement: ["voiceprintRecognition", "voiceClone", "knowledgeBase", "mcpAccessPoint", "addressBook"],
                            voiceManagement: ["vad", "asr"]
                        }
                    }),
                    valueType: 'json',
                    remark: 'System Feature Menu Configuration'
                },
                (updateResult) => {
                    if (updateResult.code === 0) {
                        resolve();
                    } else {
                        // If the update fails, the parameter may not exist or another error
                        // may have occurred. Log it but do not prevent saving to localStorage.
                        console.warn('Failed to update parameter:', updateResult.msg);
                        resolve();
                    }
                },
                (error) => {
                    console.warn('Failed to update parameter:', error);
                    resolve();
                }
            );
        });
    }



    /**
     * Get all feature configuration.
     */
    getAllFeatures() {
        return this.getCurrentConfig();
    }

    /**
     * Get a simplified configuration object (for the home-page component).
     */
    getConfig() {
        const features = this.getAllFeatures();
        return {
            voiceprintRecognition: features.voiceprintRecognition?.enabled || false,
            voiceClone: features.voiceClone?.enabled || false,
            knowledgeBase: features.knowledgeBase?.enabled || false,
            mcpAccessPoint: features.mcpAccessPoint?.enabled || false,
            vad: features.vad?.enabled || false,
            asr: features.asr?.enabled || false,
            addressBook: features.addressBook?.enabled || false
        };
    }

    /**
     * Get the state of a specified feature.
     */
    getFeatureStatus(featureKey) {
        const features = this.getAllFeatures();
        return features[featureKey]?.enabled || false;
    }

    /**
     * Set a feature's state.
     */
    setFeatureStatus(featureKey, enabled) {
        const features = this.getAllFeatures();
        if (features[featureKey]) {
            features[featureKey].enabled = enabled;
            this.saveConfig(features);
            return true;
        }
        return false;
    }

    /**
     * Enable a feature.
     */
    enableFeature(featureKey) {
        return this.setFeatureStatus(featureKey, true);
    }

    /**
     * Disable a feature.
     */
    disableFeature(featureKey) {
        return this.setFeatureStatus(featureKey, false);
    }

    /**
     * Toggle a feature's state.
     */
    toggleFeature(featureKey) {
        const currentStatus = this.getFeatureStatus(featureKey);
        return this.setFeatureStatus(featureKey, !currentStatus);
    }

    /**
     * Reset all features to their default state.
     */
    resetToDefault() {
        this.saveConfig(this.defaultFeatures);
    }

    /**
     * Update the states of multiple features.
     */
    updateFeatures(featureUpdates) {
        const features = this.getAllFeatures();
        Object.keys(featureUpdates).forEach(featureKey => {
            if (features[featureKey]) {
                features[featureKey].enabled = featureUpdates[featureKey];
            } else if (this.defaultFeatures[featureKey]) {
                features[featureKey] = { ...this.defaultFeatures[featureKey] };
                features[featureKey].enabled = featureUpdates[featureKey];
            }
        });
        this.saveConfig(features);
    }

    /**
     * Get the list of enabled features.
     */
    getEnabledFeatures() {
        const features = this.getAllFeatures();
        return Object.keys(features).filter(key => features[key].enabled);
    }

    /**
     * Check whether a feature is enabled.
     */
    isFeatureEnabled(featureKey) {
        return this.getFeatureStatus(featureKey);
    }
}

// Create the singleton instance.
const featureManager = new FeatureManager();

export default featureManager;