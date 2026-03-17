# MCP Task Tracker

A Spring Boot + SQLite task management app that supports:

- REST APIs (`/api/tasks`)
- MCP-style JSON-RPC endpoint (`/mcp`)
- Browser dashboard (`/index.html`)
- Optional stdio mode for MCP clients

## Tech Stack

- Java 17
- Spring Boot 4.0.3
- Spring Web + Spring JDBC
- SQLite (`tasktracker.db`)
- Maven Wrapper (`mvnw`, `mvnw.cmd`)

## Features

- Create, update, list, and delete tasks
- Task status workflow: `TODO -> IN_PROGRESS -> DONE`
- Priority support: `LOW`, `MEDIUM`, `HIGH`
- Task count and status filtering
- JSON-RPC tools interface for MCP clients
- Smart agent tool (`smart_agent`) for prompt-based batch actions

## Project Structure

- `src/main/java/.../controller` : REST and MCP controllers
- `src/main/java/.../jsonrpc` : MCP request handling and tool dispatch
- `src/main/java/.../service` : business logic
- `src/main/java/.../repository` : database access
- `src/main/resources/schema.sql` : auto-initialized schema
- `src/main/resources/static/index.html` : web dashboard

## Prerequisites

- Java 17+
- Internet access on first build (to download Maven dependencies)

## Quick Start (HTTP mode)

1. Build and run:

```powershell
./mvnw.cmd spring-boot:run
```

2. The app starts on:

- `http://localhost:8085`

3. Open dashboard:

- `http://localhost:8085/index.html`

4. MCP health check:

```powershell
curl http://localhost:8085/mcp/health
```

## REST API

Base path: `http://localhost:8085/api/tasks`

### Create task

```http
POST /api/tasks
Content-Type: application/json

{
  "title": "Finish README",
  "description": "Add setup and API docs",
  "priority": "HIGH"
}
```

### List tasks

```http
GET /api/tasks
GET /api/tasks?status=TODO
```

### Get by ID

```http
GET /api/tasks/{id}
```

### Update status

```http
PUT /api/tasks/{id}/status
Content-Type: application/json

{
  "status": "IN_PROGRESS"
}
```

### Update task fields

```http
PUT /api/tasks/{id}
Content-Type: application/json

{
  "title": "Updated title",
  "priority": "LOW"
}
```

### Delete task

```http
DELETE /api/tasks/{id}
```

### Count tasks

```http
GET /api/tasks/count
```

## MCP JSON-RPC API (HTTP)

Endpoint: `POST http://localhost:8085/mcp`

Supported JSON-RPC methods:

- `initialize`
- `tools/list`
- `tools/call`

Supported tools (`tools/call` -> `params.name`):

- `create_task`
- `get_all_tasks`
- `get_task`
- `update_status`
- `delete_task`
- `get_task_count`
- `smart_agent`

### Example: list tools

```json
{
  "jsonrpc": "2.0",
  "id": 1,
  "method": "tools/list"
}
```

### Example: create task via MCP

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "create_task",
    "arguments": {
      "title": "Fix bug #42",
      "description": "Null check in controller",
      "priority": "HIGH"
    }
  }
}
```

## Run in stdio mode (for MCP desktop/client integration)

1. Build jar:

```powershell
./mvnw.cmd clean package -DskipTests
```

2. Run with stdio profile:

```powershell
java -jar target/mcp-task-tracker-0.0.1-SNAPSHOT.jar --spring.profiles.active=stdio
```

Notes:

- In stdio mode, logs are redirected to `stderr` so `stdout` stays JSON-only.
- If you use `mcp-server.bat`, update the jar path inside that script to your local workspace.

## Database

- SQLite file: `tasktracker.db` (created in project root)
- Schema auto-runs from `src/main/resources/schema.sql`
- Data persists across restarts

## Helpful Scripts

- `build_jar.bat` : build jar and write output to `build_out.txt`
- `mcp-server.bat` : start jar in stdio profile (path may need editing)
- `run_test.ps1`, `test_script.bat` : local test helpers

## Troubleshooting

- Port mismatch: this app is configured for `8085` in `application.properties`.
- If MCP POST fails but `/mcp/health` works, check JSON payload format and `Content-Type: application/json`.
- If classes fail to resolve in IDE, reimport Maven project and ensure Java 17 SDK is selected.

## Known Note

The valid Java package is:

- `com.tasktracker.mcp_task_tracker`

(Using a hyphen in Java package names is invalid.)
