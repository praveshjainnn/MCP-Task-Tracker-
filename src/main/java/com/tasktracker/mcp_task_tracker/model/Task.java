package com.tasktracker.mcp_task_tracker.model;

import java.time.LocalDateTime;

// This class represents ONE task in our system
// Every field here = one column in our database table
public class Task {

    // Unique ID for each task - we'll generate this ourselves
    private String id;

    // The title of the task e.g. "Build Login Page"
    private String title;

    // Optional longer description
    private String description;

    // Current status - uses our enum (only TODO/IN_PROGRESS/DONE allowed)
    private TaskStatus status;

    // Priority level - uses our enum (only LOW/MEDIUM/HIGH allowed)
    private TaskPriority priority;

    // Timestamps - automatically set when task is created/updated
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ─── Constructor (used to CREATE a new task) ──────────────────
    public Task(String id, String title, String description,
                TaskStatus status, TaskPriority priority,
                LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ─── Empty Constructor (needed by Spring/JDBC) ────────────────
    public Task() {}

    // ─── Getters (read values) ────────────────────────────────────
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public TaskPriority getPriority() { return priority; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // ─── Setters (write values) ───────────────────────────────────
    public void setId(String id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // ─── toString (useful for logging/debugging) ──────────────────
    @Override
    public String toString() {
        return "Task{" +
            "id='" + id + '\'' +
            ", title='" + title + '\'' +
            ", status=" + status +
            ", priority=" + priority +
            '}';
    }
}