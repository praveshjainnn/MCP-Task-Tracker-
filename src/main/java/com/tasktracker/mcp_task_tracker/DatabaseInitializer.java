package com.tasktracker.mcp_task_tracker;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// @Component tells Spring: "Hey, manage this class for me"
// CommandLineRunner means: "Run the run() method once after startup"
@Component
public class DatabaseInitializer implements CommandLineRunner {

    // Logger lets us print messages to the console properly
    // Instead of System.out.println (bad practice), we use a Logger
    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);

    // JdbcTemplate is Spring's helper for running SQL queries
    // @Autowired means: "Spring, inject this for me automatically"
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {

        // Query SQLite to count how many tables named 'tasks' exist
        // If it returns 1, our table was created successfully
        Integer tableCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='tasks'",
            Integer.class
        );

        if (tableCount != null && tableCount > 0) {
            logger.info("✅ Database initialized successfully - tasks table is ready!");
        } else {
            logger.error("❌ Database initialization failed - tasks table not found!");
        }
    }
}