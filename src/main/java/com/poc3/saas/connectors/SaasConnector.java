package com.poc3.saas.connectors;

import com.poc3.saas.model.ConnectorCapability;
import com.poc3.saas.model.ConnectorConfig;

import java.util.List;
import java.util.Map;

/**
 * Contract for all SaaS platform connectors.
 * Each connector knows how to authenticate, describe its capabilities,
 * and execute actions against its platform's API.
 */
public interface SaasConnector {

    /** Platform identifier (jira, hubspot, salesforce). */
    String platform();

    /** Human-readable display name. */
    String displayName();

    /** List of actions this connector supports. */
    List<ConnectorCapability> capabilities();

    /** Test the connection with the given config. */
    ConnectorConfig.ConnectionStatus testConnection(ConnectorConfig config);

    /**
     * Execute an action with the given parameters.
     * @return JSON string of the result.
     */
    String executeAction(String action, Map<String, Object> params, ConnectorConfig config);
}
