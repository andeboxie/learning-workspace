package com.exam.mq_demo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;

@Repository
public class LogRepository {
    private final JdbcTemplate jdbc;

    public LogRepository(JdbcTemplate j) {
        this.jdbc = j;
    }

    public Long insert(LogEntity log) {
        String sql = "INSERT INTO demo_log (action, task_id, detail, occurred_at, created_at) VALUES (?,?,?,?,?)";
        GeneratedKeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, log.action());
            ps.setObject(2, log.taskId()); // 允许 null 用 setObject，别用 setLong
            ps.setString(3, log.detail());
            ps.setTimestamp(4, Timestamp.valueOf(log.occurredAt()));
            ps.setTimestamp(5, Timestamp.valueOf(log.createdAt()));
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }
}