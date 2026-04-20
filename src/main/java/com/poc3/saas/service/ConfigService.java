package com.poc3.saas.service;

import com.poc3.saas.connectors.ConnectorRegistry;
import com.poc3.saas.connectors.SaasConnector;
import com.poc3.saas.model.ConnectorConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

/**
 * Manages API key storage, connection testing, and connector configs.
 * In production, encrypt keys and store in a vault (AWS Secrets Manager, HashiCorp Vault).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigService {

    private final ConnectorRegistry registry;

    // In-memory config store — replace with encrypted DB / vault in production
    private final Map<String, ConnectorConfig> configs = new LinkedHashMap<>();

    /**
     * Save or update a connector configuration.
     */
    public ConnectorConfig saveConfig(String platform, String apiKey, String baseUrl, String additionalConfig) {
        var connector = registry.get(platform);
        if (connector == null) {
            throw new IllegalArgumentException("Unknown platform: " + platform);
        }

        var config = ConnectorConfig.builder()
                .platform(platform)
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .additionalConfig(additionalConfig)
                .enabled(true)
                .build();

        // Test the connection
        try {
            var status = connector.testConnection(config);
            config.setStatus(status);
            config.setLastTestedAt(Instant.now());
            config.setStatusMessage(status == ConnectorConfig.ConnectionStatus.CONNECTED
                    ? "Connected successfully" : "Connection failed");
        } catch (Exception e) {
            config.setStatus(ConnectorConfig.ConnectionStatus.ERROR);
            config.setStatusMessage("Error: " + e.getMessage());
        }

        configs.put(platform, config);
        log.info("CONFIG: saved {} config — status: {}", platform, config.getStatus());
        return config;
    }

    /**
     * Get config for a platform. Returns null if not configured.
     */
    public ConnectorConfig getConfig(String platform) {
        return configs.get(platform);
    }

    /**
     * Get all configured connectors with masked keys.
     */
    public List<Map<String, Object>> listConfigs() {
        var result = new ArrayList<Map<String, Object>>();
        for (var connector : registry.all()) {
            var cfg = configs.get(connector.platform());
            var entry = new LinkedHashMap<String, Object>();
            entry.put("platform", connector.platform());
            entry.put("displayName", connector.displayName());
            entry.put("capabilityCount", connector.capabilities().size());
            if (cfg != null) {
                entry.put("enabled", cfg.isEnabled());
                entry.put("status", cfg.getStatus().name());
                entry.put("maskedKey", cfg.getMaskedKey());
                entry.put("baseUrl", cfg.getBaseUrl());
                entry.put("statusMessage", cfg.getStatusMessage());
                entry.put("lastTestedAt", cfg.getLastTestedAt() != null ? cfg.getLastTestedAt().toString() : null);
            } else {
                entry.put("enabled", false);
                entry.put("status", "DISCONNECTED");
                entry.put("maskedKey", null);
                entry.put("baseUrl", null);
                entry.put("statusMessage", "Not configured");
                entry.put("lastTestedAt", null);
            }
            result.add(entry);
        }
        return result;
    }

    /**
     * Get the set of enabled, connected platform names.
     */
    public Set<String> enabledPlatforms() {
        var enabled = new HashSet<String>();
        for (var entry : configs.entrySet()) {
            if (entry.getValue().isEnabled()
                    && entry.getValue().getStatus() == ConnectorConfig.ConnectionStatus.CONNECTED) {
                enabled.add(entry.getKey());
            }
        }
        return enabled;
    }

    /**
     * Disconnect / remove a connector config.
     */
    public void removeConfig(String platform) {
        configs.remove(platform);
        log.info("CONFIG: removed {} config", platform);
    }

    /**
     * Re-test an existing connection.
     */
    public ConnectorConfig testConnection(String platform) {
        var config = configs.get(platform);
        if (config == null) {
            throw new IllegalArgumentException("No config for platform: " + platform);
        }
        var connector = registry.get(platform);
        try {
            var status = connector.testConnection(config);
            config.setStatus(status);
            config.setLastTestedAt(Instant.now());
            config.setStatusMessage(status == ConnectorConfig.ConnectionStatus.CONNECTED
                    ? "Connected successfully" : "Connection failed");
        } catch (Exception e) {
            config.setStatus(ConnectorConfig.ConnectionStatus.ERROR);
            config.setStatusMessage("Error: " + e.getMessage());
        }
        return config;
    }
}
