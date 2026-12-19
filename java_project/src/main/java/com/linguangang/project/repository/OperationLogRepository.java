package com.linguangang.project.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import com.linguangang.project.model.OperationLog;

/**
 * 操作日志仓库：12-16 消费者解析事件后落库
 */
@Repository
public class OperationLogRepository {
    private final JdbcTemplate jdbcTemplate;

    public OperationLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long insert(OperationLog log) {
        String sql = "INSERT INTO operation_log (action, task_id, operator_id, detail, occurred_at, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, log.action());
            // taskId / operatorId 允许为 null（删除场景或会话映射缺失），用 setObject 避免 NPE
            ps.setObject(2, log.taskId());
            ps.setObject(3, log.operatorId());
            ps.setString(4, log.detail());
            ps.setTimestamp(5, Timestamp.valueOf(log.occurredAt()));
            ps.setTimestamp(6, Timestamp.valueOf(log.createdAt()));
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    // 分页查询：按 occurred_at 倒序，供前端日志页翻页
    public List<OperationLog> findPage(int page, int size) {
        String sql = "SELECT id, action, task_id, operator_id, detail, occurred_at, created_at FROM operation_log ORDER BY occurred_at DESC, id DESC LIMIT ?, ?";
        return jdbcTemplate.query(sql, OperationLogRepository::mapRow, (page - 1) * size, size);
    }

    public int count() {
        String sql = "SELECT COUNT(*) FROM operation_log";
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    // task_id / operator_id 允许为 null（删除场景或会话映射缺失），用 getObject 避免 getLong 把 null 变成 0
    private static OperationLog mapRow(ResultSet rs, int rowNum) throws SQLException {
        Object taskIdObj = rs.getObject("task_id");
        Object operatorIdObj = rs.getObject("operator_id");
        return new OperationLog(
                rs.getLong("id"),
                rs.getString("action"),
                taskIdObj == null ? null : ((Number) taskIdObj).longValue(),
                operatorIdObj == null ? null : ((Number) operatorIdObj).longValue(),
                rs.getString("detail"),
                rs.getTimestamp("occurred_at").toLocalDateTime(),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
