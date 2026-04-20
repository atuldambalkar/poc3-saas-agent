package com.poc3.saas.model;

import lombok.*;
import java.util.List;
import java.util.Map;

/**
 * Describes what a connector can do — used by the agent
 * to decide which connector/action to use for a query.
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ConnectorCapability {
    private String platform;
    private String action;           // e.g. "list_tickets", "create_contact"
    private String description;      // human-readable for the LLM
    private String httpMethod;       // GET, POST, PUT, DELETE
    private Map<String, String> parameters;  // param name → description
}
