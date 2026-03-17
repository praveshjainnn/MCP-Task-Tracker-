package com.tasktracker.mcp_task_tracker.controller;

import com.tasktracker.mcp_task_tracker.jsonrpc.McpHandler;
import com.tasktracker.mcp_task_tracker.jsonrpc.McpRequest;
import com.tasktracker.mcp_task_tracker.jsonrpc.McpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * McpController — Handles all requests to the /mcp endpoint.
 *
 * ENDPOINT OVERVIEW:
 *   GET  /mcp/health → Health check (always works)
 *   POST /mcp        → JSON-RPC 2.0 handler (dispatches to McpHandler)
 *
 * WHY THE 500 ERROR HAPPENED BEFORE THIS CODE RAN:
 *   The error was NOT in this controller. It was in Jackson deserialization.
 *   When Spring Boot tries to deserialize the @RequestBody into McpRequest,
 *   it uses the shared ObjectMapper. The old ObjectMapper lacked JavaTimeModule.
 *   When it internally tried to establish a type mapping for any type that
 *   references LocalDateTime (transitively through Task), it would fail.
 *   This caused Spring's request handling pipeline to throw a 500 BEFORE
 *   our controller method was ever invoked — hence no log output.
 *
 * CONSUMES/PRODUCES:
 *   We explicitly set consumes and produces to application/json
 *   to ensure Content-Type negotiation doesn't cause 415 errors.
 */
@RestController
@RequestMapping("/mcp")
@CrossOrigin(origins = "*")
public class McpController {

    private static final Logger logger = LoggerFactory.getLogger(McpController.class);

    @Autowired
    private McpHandler mcpHandler;

    /**
     * POST /mcp — Main JSON-RPC 2.0 entry point.
     *
     * Spring deserializes the JSON body into McpRequest via Jackson.
     * We pass it to McpHandler which routes it based on the "method" field.
     * McpHandler always returns a McpResponse — never throws to this layer.
     * We wrap it in ResponseEntity.ok() → HTTP 200 with JSON body.
     *
     * NOTE ON ERRORS:
     *   JSON-RPC spec says: even errors are HTTP 200 with an "error" field in the body.
     *   Only true infrastructure failures (like Jackson can't deserialize) give HTTP 500.
     *   The try/catch here is a safety net for any unexpected exceptions.
     */
    @PostMapping(
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<?> handleMcp(@RequestBody McpRequest request) {
        try {
            logger.info("=== MCP REQUEST RECEIVED ===");
            logger.info("  jsonrpc : {}", request.getJsonrpc());
            logger.info("  id      : {}", request.getId());
            logger.info("  method  : {}", request.getMethod());

            McpResponse response = mcpHandler.handle(request);

            logger.info("=== MCP RESPONSE SENT === (method: {})", request.getMethod());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            // This should never happen — McpHandler catches all exceptions internally.
            // If we get here, it means something failed at the Spring/Jackson level.
            logger.error("=== MCP CONTROLLER UNEXPECTED ERROR ===", e);
            return ResponseEntity
                .internalServerError()
                .body("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * GET /mcp/health — Simple health check endpoint.
     * If this returns 200 but POST /mcp returns 500,
     * the issue is always in @RequestBody deserialization.
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("MCP Task Tracker is running!");
    }
}