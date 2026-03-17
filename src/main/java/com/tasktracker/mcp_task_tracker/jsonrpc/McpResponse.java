package com.tasktracker.mcp_task_tracker.jsonrpc;

import java.util.ArrayList;
import java.util.List;

/**
 * McpResponse — Represents a JSON-RPC 2.0 response.
 *
 * JSON-RPC 2.0 SUCCESS format:
 * {
 *   "jsonrpc": "2.0",
 *   "id": 1,
 *   "result": { ... }
 * }
 *
 * JSON-RPC 2.0 ERROR format:
 * {
 *   "jsonrpc": "2.0",
 *   "id": 1,
 *   "error": { "code": -32601, "message": "Method not found" }
 * }
 *
 * NOTE: A valid response has EITHER "result" OR "error", never both.
 * Jackson serializes null fields — we DON'T use @JsonInclude(NON_NULL) here
 * intentionally to keep this simple. The result/error will be null when not set.
 *
 * WHY ArrayList instead of List.of()?
 *   List.of() creates an IMMUTABLE list. Some serialization paths and proxy
 *   frameworks (like Mockito or CGLib) may try to modify the list and fail.
 *   ArrayList is mutable and safe everywhere.
 */
public class McpResponse {

    // Standard JSON-RPC 2.0 error codes
    public static final int METHOD_NOT_FOUND = -32601;
    public static final int INVALID_PARAMS   = -32602;
    public static final int INTERNAL_ERROR   = -32603;
    public static final int INVALID_REQUEST  = -32600;

    private String jsonrpc = "2.0";
    private Object id;
    private Object result;
    private ErrorObject error;

    // ── Static factory methods ──────────────────────────────────────────────

    /**
     * Creates a success response with MCP-style text content.
     * Used for tools/call responses that return human-readable text.
     */
    public static McpResponse success(Object id, String text) {
        McpResponse r = new McpResponse();
        r.id = id;
        r.result = new ResultContent(text);
        return r;
    }

    /**
     * Creates a success response with a raw Java object as the result.
     * Jackson will serialize the object to JSON automatically.
     * Used for initialize and tools/list responses.
     */
    public static McpResponse raw(Object id, Object result) {
        McpResponse r = new McpResponse();
        r.id = id;
        r.result = result;
        return r;
    }

    /**
     * Creates a JSON-RPC 2.0 error response.
     * Use the static error code constants (METHOD_NOT_FOUND, etc.).
     */
    public static McpResponse error(Object id, int code, String msg) {
        McpResponse r = new McpResponse();
        r.id = id;
        r.error = new ErrorObject(code, msg);
        return r;
    }

    // ── Getters (Jackson uses these for serialization) ──────────────────────

    public String getJsonrpc() { return jsonrpc; }
    public Object getId()      { return id; }
    public Object getResult()  { return result; }
    public ErrorObject getError() { return error; }

    // ── Inner classes ───────────────────────────────────────────────────────

    /**
     * MCP protocol format for tool call results:
     * { "content": [ { "type": "text", "text": "..." } ] }
     */
    public static class ResultContent {
        private List<ContentItem> content;

        public ResultContent(String text) {
            // Use ArrayList (mutable) — NOT List.of() (immutable)
            this.content = new ArrayList<>();
            this.content.add(new ContentItem(text));
        }

        public List<ContentItem> getContent() { return content; }
    }

    /**
     * A single content item in MCP's content array.
     * The MCP protocol supports type=text, type=image, etc.
     * We only use "text" here.
     */
    public static class ContentItem {
        private String type = "text";
        private String text;

        public ContentItem(String text) { this.text = text; }
        public String getType() { return type; }
        public String getText() { return text; }
    }

    /**
     * JSON-RPC 2.0 error object format:
     * { "code": -32601, "message": "Method not found" }
     */
    public static class ErrorObject {
        private int code;
        private String message;

        public ErrorObject(int code, String message) {
            this.code = code;
            this.message = message;
        }

        public int getCode()       { return code; }
        public String getMessage() { return message; }
    }
}