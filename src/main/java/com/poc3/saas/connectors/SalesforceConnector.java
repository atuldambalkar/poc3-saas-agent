package com.poc3.saas.connectors;

import com.poc3.saas.model.ConnectorCapability;
import com.poc3.saas.model.ConnectorConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Salesforce CRM connector.
 *
 * Replace stubs with real Salesforce REST API calls:
 *   https://developer.salesforce.com/docs/atlas.en-us.api_rest.meta/api_rest/
 *
 * Authentication: OAuth 2.0 Bearer token.
 */
@Component
@Slf4j
public class SalesforceConnector implements SaasConnector {

    @Override public String platform() { return "salesforce"; }
    @Override public String displayName() { return "Salesforce"; }

    @Override
    public List<ConnectorCapability> capabilities() {
        return List.of(
            ConnectorCapability.builder()
                .platform("salesforce").action("query_records").httpMethod("GET")
                .description("Run a SOQL query against Salesforce objects")
                .parameters(Map.of("soql", "SOQL query string"))
                .build(),
            ConnectorCapability.builder()
                .platform("salesforce").action("list_opportunities").httpMethod("GET")
                .description("List open opportunities with pipeline info")
                .parameters(Map.of(
                    "stage", "Filter by stage (optional)",
                    "owner", "Filter by owner email (optional)"
                )).build(),
            ConnectorCapability.builder()
                .platform("salesforce").action("get_account").httpMethod("GET")
                .description("Get details for a Salesforce account")
                .parameters(Map.of("account_id", "Account ID or name"))
                .build(),
            ConnectorCapability.builder()
                .platform("salesforce").action("create_lead").httpMethod("POST")
                .description("Create a new lead in Salesforce")
                .parameters(Map.of(
                    "first_name", "First name",
                    "last_name", "Last name",
                    "email", "Email address",
                    "company", "Company name",
                    "source", "Lead source"
                )).build(),
            ConnectorCapability.builder()
                .platform("salesforce").action("update_opportunity").httpMethod("PUT")
                .description("Update an opportunity's stage or amount")
                .parameters(Map.of(
                    "opportunity_id", "Opportunity ID",
                    "stage", "New stage name",
                    "amount", "Updated amount (optional)"
                )).build()
        );
    }

    @Override
    public ConnectorConfig.ConnectionStatus testConnection(ConnectorConfig config) {
        log.info("SALESFORCE: testing connection to {}", config.getBaseUrl());
        if (config.getApiKey() != null && !config.getApiKey().isBlank()) {
            return ConnectorConfig.ConnectionStatus.CONNECTED;
        }
        return ConnectorConfig.ConnectionStatus.ERROR;
    }

    @Override
    public String executeAction(String action, Map<String, Object> params, ConnectorConfig config) {
        log.info("SALESFORCE: executing {} with params {}", action, params);

        return switch (action) {
            case "query_records" -> """
                {"totalSize":2,"records":[
                  {"Id":"001A","Name":"Acme Corp","Type":"Customer","AnnualRevenue":5200000},
                  {"Id":"001B","Name":"Globex Inc","Type":"Prospect","AnnualRevenue":1800000}
                ]}
                """;
            case "list_opportunities" -> """
                {"opportunities":[
                  {"id":"006A","name":"Acme Expansion","amount":120000,"stage":"Negotiation","probability":75,"owner":"rep@company.com","closeDate":"2025-05-15"},
                  {"id":"006B","name":"Globex New Business","amount":85000,"stage":"Proposal","probability":50,"owner":"rep@company.com","closeDate":"2025-06-01"},
                  {"id":"006C","name":"Initech Renewal","amount":200000,"stage":"Closed Won","probability":100,"owner":"mgr@company.com","closeDate":"2025-04-01"}
                ],"totalPipeline":405000}
                """;
            case "get_account" -> """
                {"id":"001A","name":"Acme Corp","type":"Customer","industry":"Technology",
                 "annualRevenue":5200000,"employees":250,"website":"https://acme.example.com",
                 "contacts":[{"name":"Jane Doe","title":"VP Engineering","email":"jane@acme.com"}],
                 "openOpportunities":1,"lifetimeValue":340000}
                """;
            case "create_lead" -> """
                {"id":"00QA","firstName":"%s","lastName":"%s","email":"%s","company":"%s","status":"New","created":true}
                """.formatted(
                    params.getOrDefault("first_name", "New"),
                    params.getOrDefault("last_name", "Lead"),
                    params.getOrDefault("email", "lead@example.com"),
                    params.getOrDefault("company", "Unknown")
                );
            case "update_opportunity" -> """
                {"id":"%s","previousStage":"Proposal","newStage":"%s","success":true}
                """.formatted(
                    params.getOrDefault("opportunity_id", "006A"),
                    params.getOrDefault("stage", "Negotiation")
                );
            default -> "{\"error\":\"Unknown action: " + action + "\"}";
        };
    }
}
