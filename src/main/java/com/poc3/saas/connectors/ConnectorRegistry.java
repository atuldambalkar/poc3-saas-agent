package com.poc3.saas.connectors;

import com.poc3.saas.model.ConnectorCapability;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Auto-discovers all SaasConnector beans and provides
 * lookup by platform name.
 */
@Component
public class ConnectorRegistry {

    private final Map<String, SaasConnector> connectors = new LinkedHashMap<>();

    public ConnectorRegistry(List<SaasConnector> connectorBeans) {
        connectorBeans.forEach(c -> connectors.put(c.platform(), c));
    }

    public SaasConnector get(String platform) {
        return connectors.get(platform);
    }

    public Collection<SaasConnector> all() {
        return connectors.values();
    }

    public Set<String> platforms() {
        return connectors.keySet();
    }

    /** Build a capability description for all enabled connectors. */
    public String describeCapabilities(Set<String> enabledPlatforms) {
        var sb = new StringBuilder();
        for (var c : connectors.values()) {
            if (!enabledPlatforms.contains(c.platform())) continue;
            sb.append("\n## ").append(c.displayName()).append(" (").append(c.platform()).append(")\n");
            for (var cap : c.capabilities()) {
                sb.append("- ").append(cap.getAction()).append(": ").append(cap.getDescription()).append("\n");
                cap.getParameters().forEach((k, v) ->
                    sb.append("    ").append(k).append(": ").append(v).append("\n")
                );
            }
        }
        return sb.toString();
    }

    /** Get all capabilities as structured data for the LLM. */
    public List<ConnectorCapability> allCapabilities(Set<String> enabledPlatforms) {
        var caps = new ArrayList<ConnectorCapability>();
        for (var c : connectors.values()) {
            if (enabledPlatforms.contains(c.platform())) {
                caps.addAll(c.capabilities());
            }
        }
        return caps;
    }
}
