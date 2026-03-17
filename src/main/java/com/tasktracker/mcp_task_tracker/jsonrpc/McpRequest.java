package com.tasktracker.mcp_task_tracker.jsonrpc;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

/**
 * McpRequest — Represents an incoming JSON-RPC 2.0 request.
 *
 * JSON-RPC 2.0 format:
 * {
 * "jsonrpc": "2.0",
 * "id": 1,
 * "method": "tools/call",
 * "params": { ... }
 * }
 *
 * WHY @JsonIgnoreProperties(ignoreUnknown = true)?
 * MCP clients may send extra fields we don't care about.
 * This annotation tells Jackson: "Don't throw an error for unknown fields."
 *
 * WHY Map<String, Object> for params?
 * The "params" field has different shapes depending on the method.
 * Map is a flexible structure that can hold any JSON object shape natively.
 *
 * WHY Object for id?
 * JSON-RPC 2.0 spec says: id can be a string, number, or null.
 * We use Object so Jackson accepts all three. We echo it back in responses.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class McpRequest {

    private String jsonrpc;
    private Object id;
    private String method;
    private Map<String, Object> params;

    // Default no-arg constructor required for Jackson deserialization
    public McpRequest() {
    }

    public String getJsonrpc() {
        return jsonrpc;
    }

    public void setJsonrpc(String jsonrpc) {
        this.jsonrpc = jsonrpc;
    }

    public Object getId() {
        return id;
    }

    public void setId(Object id) {
        this.id = id;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }
}