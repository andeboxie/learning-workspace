package com.linguangang.project.repository;

import org.springframework.dao.EmptyResultDataAccessException;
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
        String sql = "SELECT id, user_id, title, status, created_at, updated_at, description FROM task ORDER BY created_at DESC, id DESC";
        return jdbcTemplate.query(sql, TaskRepository::mapRow);
    }

    public Task findById(Long id) {
        String sql = "SELECT id, user_id, title, status, created_at, updated_at, description FROM task WHERE id = ?";
        try {
            return jdbcTemplate.queryForObject(sql, TaskRepository::mapRow, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private static Task mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Task(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getInt("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime(),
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

    public boolean update(Long id, Task task) {
        String sql = "UPDATE task SET title = ?, status = ?, description = ? WHERE id = ?";
        return jdbcTemplate.update(sql, task.title(), task.status(), task.description(), id) > 0;
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM task WHERE id = ?";
        return jdbcTemplate.update(sql, id) > 0;
    }

    public int count() {
        String sql = "SELECT COUNT(*) FROM task";
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    public List<Task> findPage(int page, int size) {
        String sql = "SELECT id, user_id, title, status, created_at, updated_at, description FROM task ORDER BY created_at DESC, id DESC LIMIT ?, ?";
        return jdbcTemplate.query(sql, TaskRepository::mapRow, (page - 1) * size, size);
    }
}
