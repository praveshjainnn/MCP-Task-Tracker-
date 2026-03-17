package com.tasktracker.mcp_task_tracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * AppConfig — Spring configuration class.
 *
 * WHY THIS MATTERS:
 * Spring Boot uses ONE shared ObjectMapper for ALL JSON serialization/deserialization.
 * This includes:
 *   - Deserializing incoming @RequestBody (e.g., McpRequest)
 *   - Serializing @ResponseBody (e.g., McpResponse)
 *
 * PROBLEM WITHOUT THIS FIX:
 *   Task.java has LocalDateTime fields (createdAt, updatedAt).
 *   The DEFAULT ObjectMapper does NOT know how to serialize Java 8 date/time types.
 *   When Jackson encounters LocalDateTime, it throws:
 *     "com.fasterxml.jackson.databind.exc.InvalidDefinitionException:
 *      Java 8 date/time type not supported by default"
 *   This exception happens BEFORE the controller method is even called,
 *   explaining why the "=== MCP REQUEST RECEIVED ===" log never appears.
 *
 * FIX:
 *   Register JavaTimeModule so Jackson can handle LocalDateTime.
 *   Disable WRITE_DATES_AS_TIMESTAMPS so dates are ISO strings, not numbers.
 *   Mark as @Primary so Spring Boot uses this bean everywhere.
 */
@Configuration
public class AppConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // ── Register Java 8 date/time support ──────────────────────────
        // Without this, LocalDateTime in Task.java causes serialization failure
        mapper.registerModule(new JavaTimeModule());

        // ── Write dates as ISO strings, not timestamp numbers ───────────
        // e.g. "2024-03-10T14:30:00" instead of 1709818200000
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return mapper;
    }
}