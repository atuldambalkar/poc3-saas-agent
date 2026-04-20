package com.poc3.saas.controller;

import com.poc3.saas.service.ConfigService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private final ConfigService configService;

    /** List all connectors and their current status. */
    @GetMapping("/connectors")
    public List<Map<String, Object>> listConnectors() {
        return configService.listConfigs();
    }

    /** Save or update a connector's API key and settings. */
    @PostMapping("/connectors/{platform}")
    public ResponseEntity<?> saveConnector(
            @PathVariable String platform,
            @RequestBody ConnectorSaveRequest request) {
        try {
            var config = configService.saveConfig(
                    platform, request.getApiKey(),
                    request.getBaseUrl(), request.getAdditionalConfig());
            return ResponseEntity.ok(Map.of(
                    "platform", platform,
                    "status", config.getStatus().name(),
                    "message", config.getStatusMessage()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Re-test an existing connection. */
    @PostMapping("/connectors/{platform}/test")
    public ResponseEntity<?> testConnector(@PathVariable String platform) {
        try {
            var config = configService.testConnection(platform);
            return ResponseEntity.ok(Map.of(
                    "platform", platform,
                    "status", config.getStatus().name(),
                    "message", config.getStatusMessage()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Remove a connector configuration. */
    @DeleteMapping("/connectors/{platform}")
    public ResponseEntity<?> removeConnector(@PathVariable String platform) {
        configService.removeConfig(platform);
        return ResponseEntity.ok(Map.of("removed", platform));
    }

    @Data
    public static class ConnectorSaveRequest {
        private String apiKey;
        private String baseUrl;
        private String additionalConfig;
    }
}
