package com.tasktracker.mcp_task_tracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasktracker.mcp_task_tracker.jsonrpc.McpHandler;
import com.tasktracker.mcp_task_tracker.jsonrpc.McpRequest;
import com.tasktracker.mcp_task_tracker.jsonrpc.McpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;

// This ONLY runs when you start the app with: 
// java -jar app.jar --spring.profiles.active=stdio
// Normal HTTP mode is unaffected
@Component
@Profile("stdio")
public class StdioMcpServer implements CommandLineRunner {

    private static final Logger logger = 
        LoggerFactory.getLogger(StdioMcpServer.class);

    @Autowired
    private McpHandler mcpHandler;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public void run(String... args) throws Exception {
        logger.info("Starting MCP stdio server...");

        // Use stderr for logs so stdout stays clean for MCP communication
        // Claude Desktop reads stdout — any non-JSON there breaks things
        PrintStream out = System.out;
        System.setOut(System.err);

        BufferedReader reader = new BufferedReader(
            new InputStreamReader(System.in)
        );

        String line;
        // Read one JSON line at a time from stdin
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;

            try {
                // Parse the incoming JSON-RPC request
                McpRequest request = objectMapper.readValue(line, McpRequest.class);

                // Process it through our handler
                McpResponse response = mcpHandler.handle(request);

                // Write response as single JSON line to stdout
                String responseJson = objectMapper.writeValueAsString(response);
                out.println(responseJson);
                out.flush();

            } catch (Exception e) {
                // Send error response
                String errorJson = "{\"jsonrpc\":\"2.0\",\"id\":null," +
                    "\"error\":{\"code\":-32700,\"message\":\"Parse error: " 
                    + e.getMessage().replace("\"", "'") + "\"}}";
                out.println(errorJson);
                out.flush();
            }
        }
    }
}