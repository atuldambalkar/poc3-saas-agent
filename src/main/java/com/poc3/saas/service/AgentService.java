package com.poc3.saas.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poc3.saas.config.AnthropicClient;
import com.poc3.saas.connectors.ConnectorRegistry;
import com.poc3.saas.connectors.SaasConnector;
import com.poc3.saas.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Core agent that:
 *   1. Analyzes the user's plain-English query
 *   2. Determines which platform and action(s) to use
 *   3. Executes the action via the appropriate connector
 *   4. Synthesizes a natural-language answer
 *
 * Supports both read queries ("show me open tickets") and
 * write actions ("create a Jira ticket for the login bug").
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentService {

    private final AnthropicClient llm;
    private final ConnectorRegistry connectors;
    private final ConfigService configService;
    private final ObjectMapper mapper = new ObjectMapper();

    private static final String ROUTER_SYSTEM = """
        You are an AI agent router. Given a user query and a list of available
        SaaS platform capabilities, determine:

        1. Which platform to use
        2. Which action to call
        3. What parameters to pass

        You may call MULTIPLE actions if needed to answer a complex question.

        Respond with a JSON array of action calls. Each element:
        {
          "platform": "jira|hubspot|salesforce",
          "action": "action_name",
          "params": {"key": "value"},
          "reason": "why this action is needed"
        }

        If the query cannot be answered with available capabilities, return:
        [{"platform":"none","action":"none","params":{},"reason":"explanation"}]

        Respond ONLY with the JSON array, no markdown.
        """;

    private static final String SYNTH_SYSTEM = """
        You are a helpful AI assistant integrated with business SaaS platforms.
        Given the user's original question and raw data from platform APIs,
        provide a clear, concise, actionable answer.

        Format data in a readable way. Highlight key metrics, deadlines,
        and action items. If you performed actions (created, updated, etc.),
        confirm what was done.

        Be direct and professional — this is a business tool.
        """;

    /**
     * Process a user query end-to-end.
     */
    public AgentResponse process(AgentRequest request) {
        var enabledPlatforms = configService.enabledPlatforms();
        if (enabledPlatforms.isEmpty()) {
            return AgentResponse.builder()
                    .answer("No SaaS platforms are configured. Please go to Settings and connect at least one platform.")
                    .build();
        }

        // If user specified a platform, filter to just that one
        if (request.getPlatform() != null && !request.getPlatform().isBlank()) {
            if (!enabledPlatforms.contains(request.getPlatform())) {
                return AgentResponse.builder()
                        .answer("Platform '" + request.getPlatform() + "' is not connected. Please configure it in Settings.")
                        .platform(request.getPlatform())
                        .build();
            }
            enabledPlatforms = Set.of(request.getPlatform());
        }

        // Step 1: Route — determine which actions to take
        String capabilitiesDesc = connectors.describeCapabilities(enabledPlatforms);
        String routerPrompt = """
            User query: %s

            Available capabilities:
            %s

            Connected platforms: %s
            """.formatted(request.getQuery(), capabilitiesDesc, enabledPlatforms);

        String routerResponse = llm.chat(ROUTER_SYSTEM, routerPrompt);
        List<Map<String, Object>> actionPlan;
        try {
            actionPlan = mapper.readValue(routerResponse, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("AGENT: failed to parse router response: {}", routerResponse);
            return AgentResponse.builder()
                    .answer("I couldn't determine how to handle your request. Could you rephrase it?")
                    .build();
        }

        // Step 2: Execute — call each action
        var actions = new ArrayList<AgentResponse.ActionTaken>();
        var dataFetched = new ArrayList<AgentResponse.DataFetched>();
        var resultsForSynthesis = new StringBuilder();
        String lastPlatform = null;

        for (var planned : actionPlan) {
            String platform = (String) planned.get("platform");
            String action = (String) planned.get("action");
            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) planned.getOrDefault("params", Map.of());
            String reason = (String) planned.getOrDefault("reason", "");

            if ("none".equals(platform)) {
                resultsForSynthesis.append("No suitable action found: ").append(reason).append("\n");
                continue;
            }

            lastPlatform = platform;
            SaasConnector connector = connectors.get(platform);
            ConnectorConfig config = configService.getConfig(platform);

            if (connector == null || config == null) {
                actions.add(AgentResponse.ActionTaken.builder()
                        .action(action).description(reason)
                        .success(false).result("Platform not available")
                        .build());
                continue;
            }

            try {
                log.info("AGENT: executing {}.{} — {}", platform, action, reason);
                String result = connector.executeAction(action, params, config);

                actions.add(AgentResponse.ActionTaken.builder()
                        .action(platform + "." + action)
                        .description(reason)
                        .success(true)
                        .result(truncate(result, 300))
                        .build());

                dataFetched.add(AgentResponse.DataFetched.builder()
                        .source(platform + "/" + action)
                        .summary(reason)
                        .recordCount(countRecords(result))
                        .build());

                resultsForSynthesis.append("--- ").append(platform).append(".").append(action)
                        .append(" ---\n").append(result).append("\n\n");

            } catch (Exception e) {
                log.error("AGENT: error executing {}.{}: {}", platform, action, e.getMessage());
                actions.add(AgentResponse.ActionTaken.builder()
                        .action(platform + "." + action)
                        .description(reason)
                        .success(false)
                        .result("Error: " + e.getMessage())
                        .build());
            }
        }

        // Step 3: Synthesize — produce a natural-language answer
        String synthPrompt = """
            User's question: %s

            Raw data from platform APIs:
            %s

            Provide a clear answer based on the data above.
            """.formatted(request.getQuery(), resultsForSynthesis);

        String answer = llm.chat(SYNTH_SYSTEM, synthPrompt);

        return AgentResponse.builder()
                .answer(answer)
                .platform(lastPlatform)
                .actions(actions)
                .dataFetched(dataFetched)
                .build();
    }

    private String truncate(String s, int maxLen) {
        return s.length() > maxLen ? s.substring(0, maxLen) + "..." : s;
    }

    private int countRecords(String json) {
        try {
            var node = mapper.readTree(json);
            for (var field : List.of("issues", "contacts", "deals", "opportunities", "records")) {
                if (node.has(field) && node.get(field).isArray()) {
                    return node.get(field).size();
                }
            }
        } catch (Exception ignored) {}
        return 1;
    }
}
