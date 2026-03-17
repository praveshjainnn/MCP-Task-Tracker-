package com.tasktracker.mcp_task_tracker.jsonrpc;

import com.tasktracker.mcp_task_tracker.model.Task;
import com.tasktracker.mcp_task_tracker.model.TaskPriority;
import com.tasktracker.mcp_task_tracker.model.TaskStatus;
import com.tasktracker.mcp_task_tracker.service.TaskService;
import com.tasktracker.mcp_task_tracker.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * McpHandler — Business logic for all MCP/JSON-RPC method calls.
 *
 * HOW IT CONNECTS:
 * McpController → McpHandler → TaskService → TaskRepository → SQLite DB
 *
 * SUPPORTED MCP METHODS:
 * - initialize : Returns server capability info
 * - tools/list : Lists all available tool definitions
 * - tools/call : Executes a named tool with given arguments
 *
 * SUPPORTED TOOLS (in tools/call):
 * - create_task : Creates a new task (title, description, priority)
 * - get_all_tasks : Returns all tasks, optionally filtered by status
 * - get_task : Returns a single task by ID
 * - update_status : Updates a task's status (TODO → IN_PROGRESS → DONE)
 * - delete_task : Deletes a task by ID
 * - get_task_count: Returns total task count
 *
 * NOTE ON JSON:
 * We use standard Java Maps/Lists for Jackson parsing to completely avoid
 * JsonNode deserialization errors when using Spring Boot defaults.
 */
@Component
public class McpHandler {

    private static final Logger logger = LoggerFactory.getLogger(McpHandler.class);

    @Autowired
    private TaskService taskService;

    @Autowired
    private AiService aiService;

    // ── Main dispatcher ─────────────────────────────────────────────────────

    public McpResponse handle(McpRequest request) {
        try {
            String method = request.getMethod();
            logger.info("MCP method dispatching: {}", method);

            if (method == null) {
                return McpResponse.error(request.getId(),
                        McpResponse.INVALID_REQUEST, "Method is required");
            }

            switch (method) {
                case "initialize":
                    return handleInitialize(request);
                case "tools/list":
                    return handleToolsList(request);
                case "tools/call":
                    return handleToolsCall(request);
                default:
                    return McpResponse.error(request.getId(),
                            McpResponse.METHOD_NOT_FOUND, "Method not found: " + method);
            }
        } catch (Exception e) {
            logger.error("McpHandler.handle() threw unexpected exception", e);
            return McpResponse.error(request.getId(),
                    McpResponse.INTERNAL_ERROR, e.getMessage());
        }
    }

    // ── Method handlers ─────────────────────────────────────────────────────

    /**
     * initialize — Returns server capability info.
     *
     * Expected response:
     * {
     * "jsonrpc": "2.0",
     * "id": 1,
     * "result": {
     * "protocolVersion": "2024-11-05",
     * "serverInfo": { "name": "mcp-task-tracker", "version": "1.0.0" }
     * }
     * }
     */
    private McpResponse handleInitialize(McpRequest request) {
        logger.info("Handling initialize");
        InitializeResult result = new InitializeResult();
        return McpResponse.raw(request.getId(), result);
    }

    /**
     * tools/list — Returns the list of available tools with their schemas.
     *
     * Expected response:
     * {
     * "jsonrpc": "2.0",
     * "id": 1,
     * "result": {
     * "tools": [ { "name": "create_task", "description": "..." }, ... ]
     * }
     * }
     */
    private McpResponse handleToolsList(McpRequest request) {
        logger.info("Handling tools/list");
        ToolsListResult result = new ToolsListResult();
        return McpResponse.raw(request.getId(), result);
    }

    /**
     * tools/call — Dispatches to the appropriate tool handler.
     *
     * Incoming params format:
     * {
     * "name": "create_task",
     * "arguments": { "title": "...", "description": "...", "priority": "HIGH" }
     * }
     */
    @SuppressWarnings("unchecked")
    private McpResponse handleToolsCall(McpRequest request) {
        try {
            Map<String, Object> params = request.getParams();

            // Validate params structure
            if (params == null) {
                return McpResponse.error(request.getId(),
                        McpResponse.INVALID_PARAMS, "params is required for tools/call");
            }
            if (!params.containsKey("name") || params.get("name") == null) {
                return McpResponse.error(request.getId(),
                        McpResponse.INVALID_PARAMS, "tools/call requires params.name");
            }

            String toolName = params.get("name").toString();

            // "arguments" is optional — default to empty object if missing
            Map<String, Object> args = params.containsKey("arguments") && params.get("arguments") instanceof Map
                    ? (Map<String, Object>) params.get("arguments")
                    : new HashMap<>();

            logger.info("Calling tool: {} with args: {}", toolName, args);

            switch (toolName) {
                case "create_task":
                    return toolCreateTask(request.getId(), args);
                case "get_all_tasks":
                    return toolGetAllTasks(request.getId(), args);
                case "get_task":
                    return toolGetTask(request.getId(), args);
                case "update_status":
                    return toolUpdateStatus(request.getId(), args);
                case "delete_task":
                    return toolDeleteTask(request.getId(), args);
                case "get_task_count":
                    return toolGetTaskCount(request.getId());
                case "smart_agent":
                    return toolSmartAgent(request.getId(), args);
                default:
                    return McpResponse.error(request.getId(),
                            McpResponse.METHOD_NOT_FOUND, "Unknown tool: " + toolName);
            }
        } catch (Exception e) {
            logger.error("tools/call error", e);
            return McpResponse.error(request.getId(),
                    McpResponse.INTERNAL_ERROR, e.getMessage());
        }
    }

    // ── Tool implementations ─────────────────────────────────────────────────

    /**
     * create_task — Creates a new task.
     *
     * Arguments:
     * - title (required) : Task title
     * - description (optional) : Task description
     * - priority (optional) : LOW | MEDIUM | HIGH (default: MEDIUM)
     *
     * Example:
     * { "name": "create_task", "arguments": { "title": "Fix bug #42", "priority":
     * "HIGH" } }
     */
    private McpResponse toolCreateTask(Object id, Map<String, Object> args) {
        String title = args.containsKey("title") && args.get("title") != null ? args.get("title").toString().trim()
                : null;

        if (title == null || title.isEmpty()) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, "title is required");
        }

        String description = args.containsKey("description") && args.get("description") != null
                ? args.get("description").toString()
                : null;

        TaskPriority priority = TaskPriority.MEDIUM; // safe default
        if (args.containsKey("priority") && args.get("priority") != null) {
            try {
                priority = TaskPriority.valueOf(args.get("priority").toString().toUpperCase());
            } catch (IllegalArgumentException e) {
                return McpResponse.error(id, McpResponse.INVALID_PARAMS,
                        "Invalid priority. Use: LOW, MEDIUM, or HIGH");
            }
        }

        Task task = taskService.createTask(title, description, priority);
        return McpResponse.success(id,
                "✅ Created task: \"" + task.getTitle() + "\" [ID: " + task.getId() + "] Priority: "
                        + task.getPriority());
    }

    /**
     * get_all_tasks — Returns all tasks, optionally filtered by status.
     *
     * Arguments:
     * - status (optional) : TODO | IN_PROGRESS | DONE
     *
     * Example:
     * { "name": "get_all_tasks", "arguments": { "status": "TODO" } }
     */
    private McpResponse toolGetAllTasks(Object id, Map<String, Object> args) {
        List<Task> tasks;

        if (args.containsKey("status") && args.get("status") != null) {
            try {
                TaskStatus filterStatus = TaskStatus.valueOf(args.get("status").toString().toUpperCase());
                tasks = taskService.getTasksByStatus(filterStatus);
            } catch (IllegalArgumentException e) {
                return McpResponse.error(id, McpResponse.INVALID_PARAMS,
                        "Invalid status. Use: TODO, IN_PROGRESS, or DONE");
            }
        } else {
            tasks = taskService.getAllTasks();
        }

        if (tasks.isEmpty()) {
            return McpResponse.success(id, "📋 No tasks found.");
        }

        String text = tasks.stream()
                .map(t -> String.format("[%s] [%s] %s (ID: %s)",
                        t.getStatus(), t.getPriority(), t.getTitle(), t.getId()))
                .collect(Collectors.joining("\n"));

        return McpResponse.success(id, "📋 Tasks (" + tasks.size() + " total):\n" + text);
    }

    /**
     * get_task — Returns a single task by ID.
     *
     * Arguments:
     * - id (required) : Task UUID
     *
     * Example:
     * { "name": "get_task", "arguments": { "id": "abc-123" } }
     */
    private McpResponse toolGetTask(Object responseId, Map<String, Object> args) {
        if (!args.containsKey("id") || args.get("id") == null) {
            return McpResponse.error(responseId, McpResponse.INVALID_PARAMS, "id is required");
        }

        String taskId = args.get("id").toString();
        try {
            Task task = taskService.getTaskById(taskId);
            String text = String.format(
                    "🔍 Task Details:\n" +
                            "  ID:          %s\n" +
                            "  Title:       %s\n" +
                            "  Description: %s\n" +
                            "  Status:      %s\n" +
                            "  Priority:    %s\n" +
                            "  Created:     %s\n" +
                            "  Updated:     %s",
                    task.getId(), task.getTitle(),
                    task.getDescription() != null ? task.getDescription() : "(none)",
                    task.getStatus(), task.getPriority(),
                    task.getCreatedAt(), task.getUpdatedAt());
            return McpResponse.success(responseId, text);
        } catch (RuntimeException e) {
            return McpResponse.error(responseId, McpResponse.INVALID_PARAMS, e.getMessage());
        }
    }

    /**
     * update_status — Updates a task's status.
     *
     * Arguments:
     * - id (required) : Task UUID
     * - status (required) : TODO | IN_PROGRESS | DONE
     *
     * Business rule (enforced by TaskService):
     * Cannot move a DONE task back to TODO.
     *
     * Example:
     * { "name": "update_status", "arguments": { "id": "abc-123", "status":
     * "IN_PROGRESS" } }
     */
    private McpResponse toolUpdateStatus(Object id, Map<String, Object> args) {
        if (!args.containsKey("id") || args.get("id") == null) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, "id is required");
        }
        if (!args.containsKey("status") || args.get("status") == null) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, "status is required");
        }

        String taskId = args.get("id").toString();
        TaskStatus newStatus;
        try {
            newStatus = TaskStatus.valueOf(args.get("status").toString().toUpperCase());
        } catch (IllegalArgumentException e) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS,
                    "Invalid status. Use: TODO, IN_PROGRESS, or DONE");
        }

        try {
            Task updated = taskService.updateTaskStatus(taskId, newStatus);
            return McpResponse.success(id,
                    "✅ Updated task \"" + updated.getTitle() + "\" → Status: " + updated.getStatus());
        } catch (RuntimeException e) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, e.getMessage());
        }
    }

    /**
     * delete_task — Deletes a task by ID.
     *
     * Arguments:
     * - id (required) : Task UUID
     *
     * Example:
     * { "name": "delete_task", "arguments": { "id": "abc-123" } }
     */
    private McpResponse toolDeleteTask(Object id, Map<String, Object> args) {
        if (!args.containsKey("id") || args.get("id") == null) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, "id is required");
        }

        String taskId = args.get("id").toString();
        try {
            taskService.deleteTask(taskId);
            return McpResponse.success(id, "🗑️ Deleted task with ID: " + taskId);
        } catch (RuntimeException e) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, e.getMessage());
        }
    }

    /**
     * get_task_count — Returns the total number of tasks.
     *
     * Example:
     * { "name": "get_task_count", "arguments": {} }
     */
    private McpResponse toolGetTaskCount(Object id) {
        int count = taskService.getTaskCount();
        return McpResponse.success(id, "📊 Total tasks in database: " + count);
    }

    /**
     * smart_agent — A simulated AI agent that performs batch actions based on natural language.
     * 
     * Arguments:
     * - prompt (required) : The instruction (e.g., "cleanup", "prioritize bugs", "start everything")
     */
    private McpResponse toolSmartAgent(Object id, Map<String, Object> args) {
        if (!args.containsKey("prompt") || args.get("prompt") == null) {
            return McpResponse.error(id, McpResponse.INVALID_PARAMS, "prompt is required");
        }

        String prompt = args.get("prompt").toString();
        try {
            String aiResult = aiService.processCommand(prompt);
            return McpResponse.success(id, aiResult);
        } catch (Exception e) {
            logger.error("AI Error processing prompt: {}", prompt, e);
            return McpResponse.error(id, McpResponse.INTERNAL_ERROR, "AI Brain threw an exception: " + e.getMessage());
        }
    }

    // ── Result shape classes (Jackson serializes these to JSON) ─────────────
    // Using plain public classes → Jackson serializes them automatically.

    public static class InitializeResult {
        public String protocolVersion = "2024-11-05";
        public ServerInfo serverInfo = new ServerInfo();
    }

    public static class ServerInfo {
        public String name = "mcp-task-tracker";
        public String version = "1.0.0";
    }

    public static class ToolsListResult {
        public List<ToolDefinition> tools;

        public ToolsListResult() {
            this.tools = new ArrayList<>();
            this.tools.add(new ToolDefinition("create_task",
                    "Create a new task with title, optional description and priority (LOW/MEDIUM/HIGH)"));
            this.tools.add(new ToolDefinition("get_all_tasks",
                    "Get all tasks. Optional: filter by status (TODO/IN_PROGRESS/DONE)"));
            this.tools.add(new ToolDefinition("get_task",
                    "Get a single task by its ID"));
            this.tools.add(new ToolDefinition("update_status",
                    "Update a task's status to TODO, IN_PROGRESS, or DONE"));
            this.tools.add(new ToolDefinition("delete_task",
                    "Delete a task by its ID"));
            this.tools.add(new ToolDefinition("get_task_count",
                    "Get the total count of all tasks"));
            this.tools.add(new ToolDefinition("smart_agent",
                    "A smart assistant that handles batch commands like 'cleanup', 'start all', etc."));
        }
    }

    public static class ToolDefinition {
        public String name;
        public String description;

        public ToolDefinition(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }
}