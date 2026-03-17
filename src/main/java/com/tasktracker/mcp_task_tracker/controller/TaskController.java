package com.tasktracker.mcp_task_tracker.controller;

import com.tasktracker.mcp_task_tracker.model.Task;
import com.tasktracker.mcp_task_tracker.model.TaskPriority;
import com.tasktracker.mcp_task_tracker.model.TaskStatus;
import com.tasktracker.mcp_task_tracker.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// @RestController = @Controller + @ResponseBody combined
// It means: "This class handles HTTP requests AND
//            automatically converts return values to JSON"
@RestController

// @RequestMapping sets the base URL for all methods in this class
// All our endpoints will start with /api/tasks
@RequestMapping("/api/tasks")
public class TaskController {

    // Spring injects our TaskService automatically
    @Autowired
    private TaskService taskService;

    // ─────────────────────────────────────────────────────────────
    // GET /api/tasks
    // Returns ALL tasks, or tasks filtered by status
    //
    // Examples:
    //   GET /api/tasks              → all tasks
    //   GET /api/tasks?status=TODO  → only TODO tasks
    // ─────────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<Task>> getAllTasks(
            // @RequestParam means: read from URL query string
            // required=false means it's optional
            // defaultValue means use this if not provided
            @RequestParam(required = false) String status) {

        List<Task> tasks;

        if (status != null) {
            // Convert string "TODO" → enum TaskStatus.TODO
            TaskStatus taskStatus = TaskStatus.valueOf(status.toUpperCase());
            tasks = taskService.getTasksByStatus(taskStatus);
        } else {
            tasks = taskService.getAllTasks();
        }

        // ResponseEntity lets us control the HTTP status code
        // HttpStatus.OK = 200
        return ResponseEntity.ok(tasks);
    }

    // ─────────────────────────────────────────────────────────────
    // GET /api/tasks/{id}
    // Returns ONE task by its ID
    //
    // Example: GET /api/tasks/a3f5c2d1-8b4e-4f7a-9c2e-1d3f5a7b9e2c
    // ─────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<?> getTaskById(
            // @PathVariable reads the {id} from the URL
            @PathVariable String id) {

        try {
            Task task = taskService.getTaskById(id);
            return ResponseEntity.ok(task);
        } catch (RuntimeException e) {
            // Task not found → return 404 with error message
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // POST /api/tasks
    // Creates a NEW task
    //
    // Request body (JSON):
    // {
    //   "title": "Build Login Page",
    //   "description": "Create HTML form",
    //   "priority": "HIGH"
    // }
    // ─────────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<?> createTask(
            // @RequestBody reads the JSON from the request body
            // and converts it to a Map automatically
            @RequestBody Map<String, String> body) {

        try {
            String title = body.get("title");
            String description = body.get("description");
            String priorityStr = body.get("priority");

            // Convert priority string to enum, default MEDIUM if not given
            TaskPriority priority = TaskPriority.MEDIUM;
            if (priorityStr != null) {
                priority = TaskPriority.valueOf(priorityStr.toUpperCase());
            }

            Task created = taskService.createTask(title, description, priority);

            // HttpStatus.CREATED = 201 (standard for successful creation)
            return ResponseEntity.status(HttpStatus.CREATED).body(created);

        } catch (IllegalArgumentException e) {
            // Validation failed (e.g. empty title)
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // PUT /api/tasks/{id}/status
    // Updates ONLY the status of a task
    //
    // Request body (JSON):
    // {
    //   "status": "IN_PROGRESS"
    // }
    // ─────────────────────────────────────────────────────────────
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {

        try {
            String statusStr = body.get("status");

            if (statusStr == null) {
                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "status field is required"));
            }

            TaskStatus newStatus = TaskStatus.valueOf(statusStr.toUpperCase());
            Task updated = taskService.updateTaskStatus(id, newStatus);

            return ResponseEntity.ok(updated);

        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid status value"));
        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // PUT /api/tasks/{id}
    // Updates title, description, or priority of a task
    //
    // Request body (JSON):
    // {
    //   "title": "New Title",
    //   "priority": "LOW"
    // }
    // ─────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTask(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {

        try {
            String title = body.get("title");
            String description = body.get("description");
            String priorityStr = body.get("priority");

            TaskPriority priority = null;
            if (priorityStr != null) {
                priority = TaskPriority.valueOf(priorityStr.toUpperCase());
            }

            Task updated = taskService.updateTask(id, title, description, priority);
            return ResponseEntity.ok(updated);

        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // DELETE /api/tasks/{id}
    // Deletes a task permanently
    // ─────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTask(@PathVariable String id) {

        try {
            taskService.deleteTask(id);
            // Return 200 with a success message
            return ResponseEntity.ok(Map.of("message", "Task deleted successfully"));

        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // GET /api/tasks/count
    // Returns total number of tasks
    // ─────────────────────────────────────────────────────────────
    @GetMapping("/count")
    public ResponseEntity<Map<String, Integer>> getCount() {
        int count = taskService.getTaskCount();
        return ResponseEntity.ok(Map.of("count", count));
    }
}