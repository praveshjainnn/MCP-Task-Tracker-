package com.tasktracker.mcp_task_tracker.model;

// An enum is like a dropdown — only these 3 values are allowed for status
public enum TaskStatus {
    TODO,        // Task created but not started
    IN_PROGRESS, // Currently being worked on
    DONE         // Completed
}