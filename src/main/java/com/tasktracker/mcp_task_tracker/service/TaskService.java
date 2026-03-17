package com.tasktracker.mcp_task_tracker.service;

import com.tasktracker.mcp_task_tracker.model.Task;
import com.tasktracker.mcp_task_tracker.model.TaskPriority;
import com.tasktracker.mcp_task_tracker.model.TaskStatus;
import com.tasktracker.mcp_task_tracker.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// @Service tells Spring: "This class contains business logic"
// Spring manages it — we can @Autowired it in controllers
@Service
public class TaskService {

    private static final Logger logger = LoggerFactory.getLogger(TaskService.class);

    // Spring automatically injects our TaskRepository here
    // We don't write: new TaskRepository() — Spring does it for us!
    @Autowired
    private TaskRepository taskRepository;

    // ─────────────────────────────────────────────────────────────
    // CREATE — Business logic for creating a new task
    //
    // Notice what this method does BEYOND just saving:
    //   1. Validates that title is not empty
    //   2. Generates a unique ID (UUID)
    //   3. Sets default status to TODO
    //   4. Sets timestamps automatically
    // The Repository knows NONE of this — it just saves what we give it
    // ─────────────────────────────────────────────────────────────
    public Task createTask(String title, String description, TaskPriority priority) {

        // ── Validation ──────────────────────────────────────────
        // Business rule: a task MUST have a title
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Task title cannot be empty");
        }

        // ── Default values ───────────────────────────────────────
        // If no priority given, default to MEDIUM
        if (priority == null) {
            priority = TaskPriority.MEDIUM;
        }

        // ── Build the Task object ────────────────────────────────
        Task task = new Task();

        // UUID.randomUUID() generates a globally unique ID
        // e.g. "a3f5c2d1-8b4e-4f7a-9c2e-1d3f5a7b9e2c"
        task.setId(UUID.randomUUID().toString());

        task.setTitle(title.trim());         // trim() removes extra spaces
        task.setDescription(description);
        task.setStatus(TaskStatus.TODO);     // new tasks always start as TODO
        task.setPriority(priority);

        // LocalDateTime.now() gets current date and time
        LocalDateTime now = LocalDateTime.now();
        task.setCreatedAt(now);
        task.setUpdatedAt(now);

        // ── Save to database via Repository ──────────────────────
        Task saved = taskRepository.save(task);
        logger.info("Created task: {} - {}", saved.getId(), saved.getTitle());

        return saved;
    }

    // ─────────────────────────────────────────────────────────────
    // GET ALL — Return all tasks
    // ─────────────────────────────────────────────────────────────
    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    // ─────────────────────────────────────────────────────────────
    // GET BY ID — Find one task, throw error if not found
    //
    // Notice: Repository returns Optional<Task>
    // Service unwraps it and throws a clear error if missing
    // The Controller doesn't need to worry about "not found" logic
    // ─────────────────────────────────────────────────────────────
    public Task getTaskById(String id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));
    }

    // ─────────────────────────────────────────────────────────────
    // GET BY STATUS — Filter tasks by their status
    // e.g. "give me all IN_PROGRESS tasks"
    // ─────────────────────────────────────────────────────────────
    public List<Task> getTasksByStatus(TaskStatus status) {
        return taskRepository.findByStatus(status);
    }

    // ─────────────────────────────────────────────────────────────
    // UPDATE STATUS — Move a task forward
    // e.g. TODO → IN_PROGRESS → DONE
    // ─────────────────────────────────────────────────────────────
    public Task updateTaskStatus(String id, TaskStatus newStatus) {

        // First check the task actually exists
        // getTaskById throws RuntimeException if not found
        Task existing = getTaskById(id);

        // Business rule: can't move a DONE task back to TODO
        if (existing.getStatus() == TaskStatus.DONE && newStatus == TaskStatus.TODO) {
            throw new IllegalStateException(
                "Cannot move a completed task back to TODO. " +
                "Create a new task instead."
            );
        }

        // Update in database
        taskRepository.updateStatus(id, newStatus);

        // Return the updated task
        existing.setStatus(newStatus);
        existing.setUpdatedAt(LocalDateTime.now());

        logger.info("Updated task {} status: {} → {}", id, existing.getStatus(), newStatus);
        return existing;
    }

    // ─────────────────────────────────────────────────────────────
    // UPDATE TASK — Edit title, description, priority
    // ─────────────────────────────────────────────────────────────
    public Task updateTask(String id, String title, String description, TaskPriority priority) {

        // Get existing task (throws if not found)
        Task existing = getTaskById(id);

        // Only update fields that were actually provided
        // null means "don't change this field"
        if (title != null && !title.trim().isEmpty()) {
            existing.setTitle(title.trim());
        }
        if (description != null) {
            existing.setDescription(description);
        }
        if (priority != null) {
            existing.setPriority(priority);
        }

        // Save updated task
        taskRepository.update(existing);
        logger.info("Updated task: {}", id);

        return existing;
    }

    // ─────────────────────────────────────────────────────────────
    // DELETE — Remove a task
    // ─────────────────────────────────────────────────────────────
    public void deleteTask(String id) {
        // Verify it exists first
        getTaskById(id);

        taskRepository.deleteById(id);
        logger.info("Deleted task: {}", id);
    }

    // ─────────────────────────────────────────────────────────────
    // COUNT — How many tasks total
    // ─────────────────────────────────────────────────────────────
    public int getTaskCount() {
        return taskRepository.count();
    }
}