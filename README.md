# PoC 3 — Configurable SaaS Integration Agent (Java / Spring Boot)

A client-ready AI agent that connects to external SaaS platforms (Jira, HubSpot,
Salesforce) via their APIs, answers natural-language questions about the data,
and takes actions — all through a polished UI with an API key configuration system.

## Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                         Browser UI                               │
│  ┌─────────────────────┐  ┌────────────────────────────────────┐ │
│  │  Config Panel       │  │  Chat Interface                    │ │
│  │  • API key entry    │  │  • Natural language queries        │ │
│  │  • Connection test  │  │  • Platform auto-detection         │ │
│  │  • Status badges    │  │  • Action confirmation chips       │ │
│  └─────────────────────┘  └────────────────────────────────────┘ │
└──────────────────────────────┬───────────────────────────────────┘
                               │  REST API
┌──────────────────────────────▼───────────────────────────────────┐
│                     Spring Boot Backend                           │
│                                                                   │
│  ┌──────────────┐   ┌──────────────────────────────────────────┐ │
│  │ ConfigService │   │          AgentService                    │ │
│  │              │   │                                          │ │
│  │ • Store keys │   │  1. Route — LLM picks platform+action   │ │
│  │ • Test conn. │   │  2. Execute — call connector             │ │
│  │ • Mask keys  │   │  3. Synthesize — LLM produces answer    │ │
│  └──────────────┘   └──────────────┬───────────────────────────┘ │
│                                    │                              │
│  ┌─────────────────────────────────▼────────────────────────────┐│
│  │              ConnectorRegistry (auto-discovered)              ││
│  │  ┌──────────────┐ ┌───────────────┐ ┌────────────────────┐  ││
│  │  │ JiraConnector│ │HubSpotConnect.│ │SalesforceConnector │  ││
│  │  │ 5 actions    │ │ 6 actions     │ │ 5 actions          │  ││
│  │  └──────┬───────┘ └──────┬────────┘ └─────────┬──────────┘  ││
│  └─────────┼────────────────┼────────────────────┼──────────────┘│
└────────────┼────────────────┼────────────────────┼───────────────┘
             ▼                ▼                    ▼
       Jira Cloud API   HubSpot API        Salesforce REST API
```

## Quick Start

```bash
# 1. Set your Anthropic key
export ANTHROPIC_API_KEY=sk-ant-...

# 2. Build & run
./mvnw spring-boot:run

# 3. Open the UI
open http://localhost:8080
```

## How It Works

### 1. Configure Connectors (Settings Panel)
Enter API keys for Jira, HubSpot, and/or Salesforce in the sidebar.
The agent tests each connection and shows a live status badge.

### 2. Ask Questions (Chat)
Type natural language queries. The agent:
- **Routes** — Claude determines which platform and action to use
- **Executes** — calls the connector with the right parameters
- **Synthesizes** — produces a clear answer from the raw API data

### 3. Take Actions
The agent can also perform write operations:
- Create Jira issues, transition statuses, add comments
- Create HubSpot contacts, deals, and notes
- Create Salesforce leads, update opportunities

## API Endpoints

| Method | Path                               | Description                  |
|--------|-------------------------------------|------------------------------|
| POST   | `/api/query`                       | Send a query to the agent    |
| GET    | `/api/config/connectors`           | List all connectors + status |
| POST   | `/api/config/connectors/{platform}`| Save API key + test          |
| POST   | `/api/config/connectors/{platform}/test` | Re-test connection    |
| DELETE | `/api/config/connectors/{platform}`| Disconnect a platform        |
| GET    | `/api/health`                      | Health check                 |

## Example Queries

```
"Show me all open Jira tickets"
"What's the total value of our HubSpot pipeline?"
"Get details on the Acme Corp Salesforce account"
"Create a Jira bug for the login timeout issue"
"Add a contact for Alex Rivera at Contoso in HubSpot"
"Move opportunity 006A to Negotiation stage"
```

## Project Structure

```
src/main/java/com/poc3/saas/
├── SaasAgentApplication.java
├── config/
│   └── AnthropicClient.java          # Anthropic Messages API wrapper
├── connectors/
│   ├── SaasConnector.java            # Connector interface
│   ├── ConnectorRegistry.java        # Auto-discovers all connectors
│   ├── JiraConnector.java            # 5 actions (list, get, create, update, comment)
│   ├── HubSpotConnector.java         # 6 actions (contacts, deals, notes)
│   └── SalesforceConnector.java      # 5 actions (query, opportunities, leads)
├── controller/
│   ├── AgentController.java          # POST /api/query
│   └── ConfigController.java         # CRUD for connector configs
├── model/
│   ├── AgentRequest.java / AgentResponse.java
│   ├── ConnectorConfig.java          # API key + status
│   └── ConnectorCapability.java      # Action descriptor
└── service/
    ├── AgentService.java             # Core agent: route → execute → synthesize
    └── ConfigService.java            # Key storage, connection testing
src/main/resources/
├── application.properties
└── static/
    └── index.html                    # Single-page UI
```

## Adding a New Connector

1. Create a class implementing `SaasConnector`
2. Annotate with `@Component`
3. Define capabilities (actions + parameters)
4. Implement `executeAction` with real API calls
5. It auto-registers — the UI and agent discover it automatically

## Production Checklist

- [ ] Replace stub responses with real HTTP calls in each connector
- [ ] Encrypt API keys at rest (AWS Secrets Manager / HashiCorp Vault)
- [ ] Add OAuth 2.0 flow for Salesforce and HubSpot
- [ ] Add rate limiting and circuit breakers on external API calls
- [ ] Persist connector configs in a database
- [ ] Add authentication to the UI and API endpoints
- [ ] Add audit logging for all actions taken
- [ ] Add WebSocket support for streaming agent responses

## Requirements

- Java 21+
- Maven 3.9+
