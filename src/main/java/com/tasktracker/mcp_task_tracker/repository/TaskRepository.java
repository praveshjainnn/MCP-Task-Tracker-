package com.tasktracker.mcp_task_tracker.repository;

import com.tasktracker.mcp_task_tracker.model.Task;
import com.tasktracker.mcp_task_tracker.model.TaskPriority;
import com.tasktracker.mcp_task_tracker.model.TaskStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TaskRepository {

    private static final Logger logger = LoggerFactory.getLogger(TaskRepository.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Task> taskRowMapper = new RowMapper<Task>() {
        @Override
        public Task mapRow(ResultSet rs, int rowNum) throws SQLException {
            Task task = new Task();
            task.setId(rs.getString("id"));
            task.setTitle(rs.getString("title"));
            task.setDescription(rs.getString("description"));
            task.setStatus(TaskStatus.valueOf(rs.getString("status")));
            task.setPriority(TaskPriority.valueOf(rs.getString("priority")));
            task.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
            task.setUpdatedAt(LocalDateTime.parse(rs.getString("updated_at")));
            return task;
        }
    };

    public Task save(Task task) {
        String sql = """
                INSERT INTO tasks (id, title, description, status, priority, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(sql,
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus().name(),
                task.getPriority().name(),
                task.getCreatedAt().toString(),
                task.getUpdatedAt().toString()
        );
        logger.info("Saved task: {}", task.getId());
        return task;
    }

    public Optional<Task> findById(String id) {
        String sql = "SELECT * FROM tasks WHERE id = ?";
        List<Task> results = jdbcTemplate.query(sql, taskRowMapper, id);
        return results.stream().findFirst();
    }

    public List<Task> findAll() {
        String sql = "SELECT * FROM tasks ORDER BY created_at DESC";
        return jdbcTemplate.query(sql, taskRowMapper);
    }

    public List<Task> findByStatus(TaskStatus status) {
        String sql = "SELECT * FROM tasks WHERE status = ? ORDER BY created_at DESC";
        return jdbcTemplate.query(sql, taskRowMapper, status.name());
    }

    public boolean updateStatus(String id, TaskStatus newStatus) {
        String sql = "UPDATE tasks SET status = ?, updated_at = ? WHERE id = ?";
        int rowsAffected = jdbcTemplate.update(sql,
                newStatus.name(),
                LocalDateTime.now().toString(),
                id
        );
        return rowsAffected > 0;
    }

    public boolean update(Task task) {
        String sql = """
                UPDATE tasks 
                SET title = ?, description = ?, status = ?, priority = ?, updated_at = ?
                WHERE id = ?
                """;
        int rowsAffected = jdbcTemplate.update(sql,
                task.getTitle(),
                task.getDescription(),
                task.getStatus().name(),
                task.getPriority().name(),
                LocalDateTime.now().toString(),
                task.getId()
        );
        return rowsAffected > 0;
    }

    public boolean deleteById(String id) {
        String sql = "DELETE FROM tasks WHERE id = ?";
        int rowsAffected = jdbcTemplate.update(sql, id);
        return rowsAffected > 0;
    }

    public int count() {
        String sql = "SELECT COUNT(*) FROM tasks";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return count != null ? count : 0;
    }
}