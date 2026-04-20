package com.poc3.saas.connectors;

import com.poc3.saas.model.ConnectorCapability;
import com.poc3.saas.model.ConnectorConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * HubSpot CRM connector.
 *
 * Replace stubs with real HubSpot API calls:
 *   https://developers.hubspot.com/docs/api/overview
 *
 * Authentication: Bearer token in Authorization header.
 */
@Component
@Slf4j
public class HubSpotConnector implements SaasConnector {

    @Override public String platform() { return "hubspot"; }
    @Override public String displayName() { return "HubSpot"; }

    @Override
    public List<ConnectorCapability> capabilities() {
        return List.of(
            ConnectorCapability.builder()
                .platform("hubspot").action("list_contacts").httpMethod("GET")
                .description("List CRM contacts with optional search filter")
                .parameters(Map.of(
                    "query", "Search query (name, email, company)",
                    "max_results", "Maximum contacts to return (default 20)"
                )).build(),
            ConnectorCapability.builder()
                .platform("hubspot").action("get_contact").httpMethod("GET")
                .description("Get a specific contact by ID or email")
                .parameters(Map.of("contact_id", "Contact ID or email address"))
                .build(),
            ConnectorCapability.builder()
                .platform("hubspot").action("create_contact").httpMethod("POST")
                .description("Create a new contact in HubSpot CRM")
                .parameters(Map.of(
                    "email", "Contact email address",
                    "first_name", "First name",
                    "last_name", "Last name",
                    "company", "Company name"
                )).build(),
            ConnectorCapability.builder()
                .platform("hubspot").action("list_deals").httpMethod("GET")
                .description("List deals/opportunities in the pipeline")
                .parameters(Map.of(
                    "stage", "Pipeline stage filter (optional)",
                    "max_results", "Maximum deals to return"
                )).build(),
            ConnectorCapability.builder()
                .platform("hubspot").action("create_deal").httpMethod("POST")
                .description("Create a new deal in the sales pipeline")
                .parameters(Map.of(
                    "name", "Deal name",
                    "amount", "Deal amount in dollars",
                    "stage", "Pipeline stage (e.g. Qualification, Proposal)",
                    "contact_id", "Associated contact ID"
                )).build(),
            ConnectorCapability.builder()
                .platform("hubspot").action("create_note").httpMethod("POST")
                .description("Add a note/activity to a contact or deal")
                .parameters(Map.of(
                    "object_id", "Contact or deal ID",
                    "object_type", "contact or deal",
                    "body", "Note text"
                )).build()
        );
    }

    @Override
    public ConnectorConfig.ConnectionStatus testConnection(ConnectorConfig config) {
        log.info("HUBSPOT: testing connection");
        if (config.getApiKey() != null && !config.getApiKey().isBlank()) {
            return ConnectorConfig.ConnectionStatus.CONNECTED;
        }
        return ConnectorConfig.ConnectionStatus.ERROR;
    }

    @Override
    public String executeAction(String action, Map<String, Object> params, ConnectorConfig config) {
        log.info("HUBSPOT: executing {} with params {}", action, params);

        return switch (action) {
            case "list_contacts" -> """
                {"contacts":[
                  {"id":"501","email":"jane.doe@acme.com","firstName":"Jane","lastName":"Doe","company":"Acme Corp","lifecycleStage":"customer","lastActivity":"2025-04-12"},
                  {"id":"502","email":"mike.ross@globex.com","firstName":"Mike","lastName":"Ross","company":"Globex Inc","lifecycleStage":"lead","lastActivity":"2025-04-10"},
                  {"id":"503","email":"sarah.chen@initech.com","firstName":"Sarah","lastName":"Chen","company":"Initech","lifecycleStage":"opportunity","lastActivity":"2025-04-09"}
                ],"total":3}
                """;
            case "get_contact" -> """
                {"id":"%s","email":"jane.doe@acme.com","firstName":"Jane","lastName":"Doe","company":"Acme Corp",
                 "phone":"+1-555-0142","lifecycleStage":"customer","totalRevenue":45000,
                 "deals":[{"id":"D-201","name":"Enterprise license","amount":45000,"stage":"Closed Won"}],
                 "lastActivity":"2025-04-12","notes":["Follow up on renewal — Q3"]}
                """.formatted(params.getOrDefault("contact_id", "501"));
            case "create_contact" -> """
                {"id":"504","email":"%s","firstName":"%s","lastName":"%s","company":"%s","created":true}
                """.formatted(
                    params.getOrDefault("email", "new@example.com"),
                    params.getOrDefault("first_name", "New"),
                    params.getOrDefault("last_name", "Contact"),
                    params.getOrDefault("company", "Unknown")
                );
            case "list_deals" -> """
                {"deals":[
                  {"id":"D-201","name":"Acme Enterprise License","amount":45000,"stage":"Closed Won","contact":"Jane Doe","closeDate":"2025-03-15"},
                  {"id":"D-202","name":"Globex Pilot Program","amount":12000,"stage":"Proposal","contact":"Mike Ross","closeDate":"2025-05-01"},
                  {"id":"D-203","name":"Initech Platform Migration","amount":78000,"stage":"Qualification","contact":"Sarah Chen","closeDate":"2025-06-30"}
                ],"total":3,"totalValue":135000}
                """;
            case "create_deal" -> """
                {"id":"D-204","name":"%s","amount":%s,"stage":"%s","created":true}
                """.formatted(
                    params.getOrDefault("name", "New Deal"),
                    params.getOrDefault("amount", "0"),
                    params.getOrDefault("stage", "Qualification")
                );
            case "create_note" -> """
                {"id":"N-301","objectId":"%s","objectType":"%s","body":"%s","created":true}
                """.formatted(
                    params.getOrDefault("object_id", "501"),
                    params.getOrDefault("object_type", "contact"),
                    params.getOrDefault("body", "")
                );
            default -> "{\"error\":\"Unknown action: " + action + "\"}";
        };
    }
}
