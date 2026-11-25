# 🛒 MCP Shopping Cart

An AI-powered Shopping Cart application built with **Spring Boot 4.1**, **Spring AI 2.0**, and the **Model Context Protocol (MCP)**. This project demonstrates a clean separation between an MCP Server (exposing shopping cart tools) and an MCP Client (providing a chat-based REST API powered by an LLM that autonomously invokes those tools).

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
  - [C4 Model](#c4-model)
    - [Level 1 — System Context](#level-1--system-context)
    - [Level 2 — Container Diagram](#level-2--container-diagram)
    - [Level 3 — Component Diagram (MCP Server)](#level-3--component-diagram-mcp-server)
    - [Level 3 — Component Diagram (MCP Client)](#level-3--component-diagram-mcp-client)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Running the MCP Server](#running-the-mcp-server)
  - [Running the MCP Client](#running-the-mcp-client)
- [API Usage](#api-usage)
- [MCP Tools Reference](#mcp-tools-reference)
- [How It Works](#how-it-works)
- [License](#license)

---

## Overview

This project is composed of **two independent Spring Boot applications** that communicate via the **Model Context Protocol (MCP)** using Streamable HTTP transport:

| Module | Role | Port |
|---|---|---|
| `mcp_shopping_cart` | **MCP Server** — Exposes shopping cart operations as MCP tools | `8081` |
| `mcp_shopping_cart_client` | **MCP Client** — Chat-based REST API that connects to an LLM (OpenAI) and discovers MCP tools automatically | `8080` |

A user sends a natural-language message (e.g., *"Add 3 apples to my cart"*) to the client's REST endpoint. The LLM interprets the intent, invokes the appropriate MCP tool on the server, and returns a human-readable response.

---

## Architecture

### C4 Model

The architecture follows the [C4 Model](https://c4model.com/) — a hierarchical approach to software architecture visualization created by Simon Brown. It uses four levels of abstraction: **Context**, **Container**, **Component**, and **Code**, allowing stakeholders to zoom in from a high-level overview to implementation details.

---

#### Level 1 — System Context

Shows the system as a whole and its interactions with external actors and systems.

```mermaid
graph TB
    User["👤 User"]
    MCP["🛒 MCP Shopping Cart System"]
    OpenAI["🤖 OpenAI API<br/>(External LLM Provider)"]

    User -->|"Sends natural-language<br/>chat messages via REST"| MCP
    MCP -->|"Sends prompts &<br/>receives completions"| OpenAI
    MCP -->|"Returns AI-generated<br/>responses"| User

    style User fill:#08427B,color:#fff
    style MCP fill:#1168BD,color:#fff
    style OpenAI fill:#999999,color:#fff
```

> **Context:** The *MCP Shopping Cart System* receives natural-language requests from a user, leverages the OpenAI API for language understanding, and manages shopping cart state internally through the Model Context Protocol.

---

#### Level 2 — Container Diagram

Zooms into the system to show the two deployable units (Spring Boot applications) and how they interact.

```mermaid
graph TB
    User["👤 User"]

    subgraph MCPSystem["MCP Shopping Cart System"]
        Client["📱 MCP Client<br/>(Spring Boot 4.1)<br/>Port 8080<br/><br/>REST API + Spring AI<br/>ChatClient + MCP Client"]
        Server["🗄️ MCP Server<br/>(Spring Boot 4.1)<br/>Port 8081<br/><br/>MCP Tool Provider<br/>Shopping Cart Service"]
        InMemory["💾 In-Memory Store<br/>(ConcurrentHashMap)"]
    end

    OpenAI["🤖 OpenAI API"]

    User -->|"POST /api/chat<br/>JSON body"| Client
    Client -->|"Streamable HTTP<br/>/mcp endpoint<br/>(MCP Protocol)"| Server
    Client -->|"Chat Completions API<br/>(HTTPS)"| OpenAI
    Server -->|"Read/Write"| InMemory

    style User fill:#08427B,color:#fff
    style Client fill:#1168BD,color:#fff
    style Server fill:#1168BD,color:#fff
    style InMemory fill:#438DD5,color:#fff
    style OpenAI fill:#999999,color:#fff
    style MCPSystem fill:#E8E8E8,color:#333
```

> **Key Insight:** The MCP Client does **not** contain any shopping cart business logic. It delegates all tool execution to the MCP Server via the standardized MCP protocol. The LLM decides *which* tools to call and *when*, based on the user's natural-language input.

---

#### Level 3 — Component Diagram (MCP Server)

Internals of the `mcp_shopping_cart` application.

```mermaid
graph TB
    subgraph MCPServer["MCP Server — mcp_shopping_cart (Port 8081)"]
        App["McpShoppingCartApplication<br/><br/>@SpringBootApplication<br/>Registers ToolCallbacks"]
        Cart["ShoppingCart<br/><br/>@Service<br/>Business Logic"]
        AddTool["@Tool addItem<br/>(name, quantity)"]
        GetTool["@Tool getItems"]
        RemoveTool["@Tool removeItem<br/>(name, quantity)"]
        Store["ConcurrentHashMap<br/><br/>Thread-safe<br/>In-Memory Store"]
        MCPEndpoint["/mcp Endpoint<br/><br/>Streamable HTTP<br/>MCP Protocol Handler"]
    end

    MCPClient["MCP Client"]

    MCPClient -->|"MCP Streamable HTTP"| MCPEndpoint
    MCPEndpoint --> App
    App -->|"Registers tools via<br/>ToolCallbacks.from()"| Cart
    Cart --> AddTool
    Cart --> GetTool
    Cart --> RemoveTool
    AddTool --> Store
    GetTool --> Store
    RemoveTool --> Store

    style MCPServer fill:#E8E8E8,color:#333
    style App fill:#1168BD,color:#fff
    style Cart fill:#438DD5,color:#fff
    style AddTool fill:#85BBF0,color:#333
    style GetTool fill:#85BBF0,color:#333
    style RemoveTool fill:#85BBF0,color:#333
    style Store fill:#438DD5,color:#fff
    style MCPEndpoint fill:#1168BD,color:#fff
    style MCPClient fill:#999999,color:#fff
```

---

#### Level 3 — Component Diagram (MCP Client)

Internals of the `mcp_shopping_cart_client` application.

```mermaid
graph TB
    subgraph MCPClient["MCP Client — mcp_shopping_cart_client (Port 8080)"]
        Controller["ChatController<br/><br/>@RestController<br/>POST /api/chat"]
        ChatConfig["ChatConfiguration<br/><br/>@Configuration<br/>Builds ChatClient with<br/>MCP tools + system prompt"]
        ToolLog["ToolLoggingConfiguration<br/><br/>@Configuration<br/>Logs discovered MCP tools<br/>at startup"]
        ChatClientBean["ChatClient<br/><br/>Spring AI<br/>Chat Client Bean"]
        MCPProvider["SyncMcpToolCallbackProvider<br/><br/>Auto-configured<br/>Discovers tools from<br/>MCP Server"]
        DTOs["ChatRequest / ChatResponse<br/><br/>Java Records<br/>API Data Transfer Objects"]
    end

    User["👤 User"]
    OpenAI["🤖 OpenAI API"]
    MCPServer["🗄️ MCP Server"]

    User -->|"POST /api/chat"| Controller
    Controller -->|"Uses"| ChatClientBean
    Controller -->|"Maps"| DTOs
    ChatConfig -->|"Builds"| ChatClientBean
    ChatConfig -->|"Injects MCP tools"| MCPProvider
    ToolLog -->|"Reads"| MCPProvider
    MCPProvider -->|"Discovers tools via<br/>MCP Streamable HTTP"| MCPServer
    ChatClientBean -->|"Sends prompts"| OpenAI
    ChatClientBean -->|"Invokes tools via"| MCPProvider

    style MCPClient fill:#E8E8E8,color:#333
    style Controller fill:#1168BD,color:#fff
    style ChatConfig fill:#438DD5,color:#fff
    style ToolLog fill:#438DD5,color:#fff
    style ChatClientBean fill:#1168BD,color:#fff
    style MCPProvider fill:#85BBF0,color:#333
    style DTOs fill:#85BBF0,color:#333
    style User fill:#08427B,color:#fff
    style OpenAI fill:#999999,color:#fff
    style MCPServer fill:#999999,color:#fff
```

---

### Sequence Diagram — End-to-End Flow

```mermaid
sequenceDiagram
    actor User
    participant Client as MCP Client<br/>(Port 8080)
    participant OpenAI as OpenAI API
    participant Server as MCP Server<br/>(Port 8081)

    User->>Client: POST /api/chat<br/>{"message": "Add 3 apples"}
    Client->>OpenAI: Chat completion request<br/>(with MCP tool definitions)
    OpenAI-->>Client: Tool call: addItem("apples", 3)
    Client->>Server: MCP tool invocation via<br/>Streamable HTTP /mcp
    Server-->>Client: "Added 3 of apples to the shopping list."
    Client->>OpenAI: Tool result returned
    OpenAI-->>Client: "I've added 3 apples to your cart! 🍎"
    Client-->>User: {"message": "I've added 3 apples to your cart! 🍎"}
```

---

## Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| **Java** | 21 | Runtime platform |
| **Spring Boot** | 4.1.1 | Application framework |
| **Spring AI** | 2.0.1 | AI/LLM integration framework |
| **Spring AI MCP Server (WebMVC)** | 2.0.1 | MCP server-side protocol implementation |
| **Spring AI MCP Client** | 2.0.1 | MCP client-side protocol & tool discovery |
| **Spring AI OpenAI Starter** | 2.0.1 | OpenAI API integration |
| **Maven** | 3.9+ | Build tool (with Maven Wrapper) |

---

## Project Structure

```
mcp-shopping-cart/
├── mcp_shopping_cart/                     # 🗄️ MCP SERVER
│   ├── pom.xml
│   ├── src/main/java/com/tleal/mcp_shopping_cart/
│   │   ├── McpShoppingCartApplication.java    # Entry point + tool registration
│   │   └── service/
│   │       └── ShoppingCart.java               # Business logic + @Tool annotations
│   └── src/main/resources/
│       └── application.properties              # Server config (port 8081, MCP settings)
│
├── mcp_shopping_cart_client/              # 📱 MCP CLIENT
│   ├── pom.xml
│   ├── src/main/java/com/tleal/mcp_shopping_cart_client/
│   │   ├── McpShoppingCartClientApplication.java  # Entry point
│   │   ├── controller/
│   │   │   └── ChatController.java                # REST API endpoint
│   │   ├── configuration/
│   │   │   ├── ChatConfiguration.java             # ChatClient bean with MCP tools
│   │   │   └── ToolLoggingConfiguration.java      # Startup tool discovery logging
│   │   └── dto/
│   │       ├── ChatRequest.java                   # Request record
│   │       └── ChatResponse.java                  # Response record
│   └── src/main/resources/
│       └── application.properties                 # Client config (OpenAI, MCP connection)
│
└── README.md
```

---

## Getting Started

### Prerequisites

- **Java 21** or later
- **Maven 3.9+** (or use the included Maven Wrapper `mvnw`)
- **OpenAI API Key** — [Get one here](https://platform.openai.com/api-keys)

### Running the MCP Server

```bash
cd mcp_shopping_cart
./mvnw spring-boot:run
```

The server starts on **port 8081** and exposes the MCP endpoint at `http://localhost:8081/mcp`.

### Running the MCP Client

1. Set your OpenAI API key in `mcp_shopping_cart_client/src/main/resources/application.properties`:

   ```properties
   spring.ai.openai.api-key=sk-your-api-key-here
   ```

   Or pass it as an environment variable:

   ```bash
   export SPRING_AI_OPENAI_API_KEY=sk-your-api-key-here
   ```

2. Start the client:

   ```bash
   cd mcp_shopping_cart_client
   ./mvnw spring-boot:run
   ```

The client starts on **port 8080** and automatically discovers tools from the MCP Server.

> [!IMPORTANT]
> Start the **MCP Server first** (port 8081), then the MCP Client (port 8080). The client connects to the server at startup to discover available tools.

---

## API Usage

### Chat Endpoint

**`POST http://localhost:8080/api/chat`**

**Request:**
```json
{
  "message": "Add 5 bananas to my shopping cart"
}
```

**Response:**
```json
{
  "message": "Done! I've added 5 bananas to your shopping cart. 🍌"
}
```

### Example Conversations

```bash
# Add items
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Add 3 apples and 2 bananas to my cart"}'

# List items
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What is in my shopping cart?"}'

# Remove items
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Remove 1 apple from my cart"}'
```

---

## MCP Tools Reference

The MCP Server exposes the following tools that the LLM can invoke:

| Tool | Parameters | Description |
|---|---|---|
| `addItem` | `name` (String), `quantity` (int) | Add an item or increase its quantity in the cart |
| `getItems` | — | Retrieve all items with their names and quantities |
| `removeItem` | `name` (String), `quantity` (int) | Remove a quantity of an item; removes entirely if quantity ≥ current |

---

## How It Works

1. **User** sends a natural-language message to `POST /api/chat`
2. **ChatController** forwards the message to the Spring AI `ChatClient`
3. **ChatClient** sends the prompt to the **OpenAI API**, including the MCP tool definitions discovered at startup
4. **OpenAI** interprets the intent and responds with a **tool call** (e.g., `addItem("apples", 3)`)
5. **Spring AI** intercepts the tool call and routes it to the **MCP Server** via Streamable HTTP
6. **MCP Server** executes the `ShoppingCart` service method and returns the result
7. The tool result is sent back to **OpenAI** for final response generation
8. The human-readable response is returned to the **User**

> [!NOTE]
> The shopping cart state is stored **in-memory** using a `ConcurrentHashMap`. Data is lost when the MCP Server is restarted. This is intentional for demonstration purposes.

---

## Key Design Decisions

| Decision | Rationale |
|---|---|
| **Streamable HTTP transport** (not STDIO) | Enables network-based communication; server and client can run on different hosts |
| **Synchronous MCP type** | Simpler request-response model suitable for CRUD tool operations |
| **In-memory storage** | Keeps the demo focused on MCP integration without database complexity |
| **`ConcurrentHashMap`** | Thread-safe for concurrent access without external dependencies |
| **Spring AI `@Tool` annotations** | Declarative tool definition; auto-registered via `ToolCallbacks.from()` |
| **`SyncMcpToolCallbackProvider`** | Auto-discovers server tools at startup; zero manual tool registration on client side |
| **`SimpleLoggerAdvisor`** | Provides observability into LLM prompt/response flow for debugging |

---

## License

This project is provided as-is for educational and demonstration purposes.
