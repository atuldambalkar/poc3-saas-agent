package com.poc3.saas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import java.time.Instant;

/**
 * Configuration for a single SaaS connector.
 * Stores the API key, base URL, and connection status.
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ConnectorConfig {
    private String platform;        // jira, hubspot, salesforce
    private String apiKey;
    private String baseUrl;         // e.g. https://yourcompany.atlassian.net
    private String additionalConfig; // extra JSON config if needed

    @Builder.Default private boolean enabled = false;
    @Builder.Default private ConnectionStatus status = ConnectionStatus.DISCONNECTED;
    private Instant lastTestedAt;
    private String statusMessage;

    public enum ConnectionStatus {
        CONNECTED, DISCONNECTED, ERROR
    }

    /** Mask the API key for safe display. */
    public String getMaskedKey() {
        if (apiKey == null || apiKey.length() < 8) return "••••••••";
        return apiKey.substring(0, 4) + "••••" + apiKey.substring(apiKey.length() - 4);
    }
}
