package com.poc3.saas.connectors;

import com.poc3.saas.model.ConnectorCapability;
import com.poc3.saas.model.ConnectorConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Jira Cloud connector.
 *
 * Replace stub responses with real Jira REST API calls:
 *   https://developer.atlassian.com/cloud/jira/platform/rest/v3/
 *
 * Authentication: API token as Basic Auth (email:token base64).
 */
@Component
@Slf4j
public class JiraConnector implements SaasConnector {

    @Override public String platform() { return "jira"; }
    @Override public String displayName() { return "Jira"; }

    @Override
    public List<ConnectorCapability> capabilities() {
        return List.of(
            ConnectorCapability.builder()
                .platform("jira").action("list_issues").httpMethod("GET")
                .description("List Jira issues with optional JQL filter")
                .parameters(Map.of(
                    "jql", "JQL query string (e.g. 'project=PROJ AND status=Open')",
                    "max_results", "Maximum issues to return (default 20)"
                )).build(),
            ConnectorCapability.builder()
                .platform("jira").action("get_issue").httpMethod("GET")
                .description("Get full details of a specific Jira issue by key")
                .parameters(Map.of("issue_key", "Issue key (e.g. PROJ-123)"))
                .build(),
            ConnectorCapability.builder()
                .platform("jira").action("create_issue").httpMethod("POST")
                .description("Create a new Jira issue")
                .parameters(Map.of(
                    "project", "Project key",
                    "summary", "Issue title",
                    "description", "Issue description",
                    "issue_type", "Type: Bug, Task, Story, Epic"
                )).build(),
            ConnectorCapability.builder()
                .platform("jira").action("update_status").httpMethod("PUT")
                .description("Transition a Jira issue to a new status")
                .parameters(Map.of(
                    "issue_key", "Issue key",
                    "status", "Target status (e.g. In Progress, Done)"
                )).build(),
            ConnectorCapability.builder()
                .platform("jira").action("add_comment").httpMethod("POST")
                .description("Add a comment to a Jira issue")
                .parameters(Map.of(
                    "issue_key", "Issue key",
                    "comment", "Comment text"
                )).build()
        );
    }

    @Override
    public ConnectorConfig.ConnectionStatus testConnection(ConnectorConfig config) {
        // TODO: GET /rest/api/3/myself with auth header
        log.info("JIRA: testing connection to {}", config.getBaseUrl());
        if (config.getApiKey() != null && !config.getApiKey().isBlank()) {
            return ConnectorConfig.ConnectionStatus.CONNECTED;
        }
        return ConnectorConfig.ConnectionStatus.ERROR;
    }

    @Override
    public String executeAction(String action, Map<String, Object> params, ConnectorConfig config) {
        log.info("JIRA: executing {} with params {}", action, params);

        // TODO: Replace with real HTTP calls to Jira REST API
        return switch (action) {
            case "list_issues" -> """
                {"issues":[
                  {"key":"PROJ-101","summary":"Fix login timeout","status":"In Progress","assignee":"alice@company.com","priority":"High","created":"2025-04-10"},
                  {"key":"PROJ-98","summary":"Update API rate limits","status":"Open","assignee":"bob@company.com","priority":"Medium","created":"2025-04-08"},
                  {"key":"PROJ-95","summary":"Dashboard loading slow","status":"In Review","assignee":"carol@company.com","priority":"High","created":"2025-04-05"}
                ],"total":3}
                """;
            case "get_issue" -> """
                {"key":"%s","summary":"Fix login timeout","status":"In Progress","assignee":"alice@company.com",
                 "description":"Users report session timeout after 5 minutes of inactivity. Expected: 30 minutes.",
                 "priority":"High","created":"2025-04-10","comments":[
                   {"author":"bob@company.com","body":"Reproduced on staging.","created":"2025-04-11"}
                 ]}
                """.formatted(params.getOrDefault("issue_key", "PROJ-101"));
            case "create_issue" -> """
                {"key":"PROJ-142","summary":"%s","status":"Open","self":"https://company.atlassian.net/browse/PROJ-142"}
                """.formatted(params.getOrDefault("summary", "New issue"));
            case "update_status" -> """
                {"key":"%s","previousStatus":"Open","newStatus":"%s","success":true}
                """.formatted(params.getOrDefault("issue_key", "PROJ-101"), params.getOrDefault("status", "In Progress"));
            case "add_comment" -> """
                {"key":"%s","commentId":"10042","success":true}
                """.formatted(params.getOrDefault("issue_key", "PROJ-101"));
            default -> "{\"error\":\"Unknown action: " + action + "\"}";
        };
    }
}
