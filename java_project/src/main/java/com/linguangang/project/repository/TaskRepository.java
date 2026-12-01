package com.linguangang.project.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.linguangang.project.model.Task;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

@Repository
public class TaskRepository {
    private final JdbcTemplate jdbcTemplate;

    public TaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Task> findAll() {
        String sql = "SELECT id, user_id, title, status, created_at, description FROM task ORDER BY created_at DESC, id DESC";
        return jdbcTemplate.query(sql, TaskRepository::mapRow);
    }

    private static Task mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Task(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getInt("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getString("description"));
    }

    public Long insert(Task task) {
        String sql = "INSERT INTO task (user_id, title, status, description) VALUES (?, ?, ?, ?)";
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, task.userId());
            ps.setString(2, task.title());
            ps.setInt(3, task.status());
            ps.setString(4, task.description());
            return ps;
        }, keyHolder);

        return keyHolder.getKey().longValue();
    }
}
