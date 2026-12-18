package com.linguangang.project.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.linguangang.project.service.TaskStatsNotifyPublisher;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 每日任务统计定时任务（12-17）：由 XXL-Job 调度中心触发，
 * 统计任务总数/今日新增/已完成/未完成，双通道输出（调度中心 + 应用日志）。
 */
@Component
public class TaskDailyStatsJob {

    private static final Logger log = LoggerFactory.getLogger(TaskDailyStatsJob.class);

    private final JdbcTemplate jdbcTemplate;
    private final TaskStatsNotifyPublisher notifyPublisher;

    public TaskDailyStatsJob(JdbcTemplate jdbcTemplate, TaskStatsNotifyPublisher notifyPublisher) {
        this.jdbcTemplate = jdbcTemplate;
        this.notifyPublisher = notifyPublisher;
    }

    @XxlJob("taskDailyStatsJob")
    public void taskDailyStatsJob() {
        try {
            LocalDate localDate = LocalDate.now();
            Date beginDate = Date.from(localDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
            Date endDate = Date.from(localDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant());
            int totalTaskCount = getTaskDailyStatsByDate(null, null, null);
            int addTaskCount = getTaskDailyStatsByDate(beginDate, endDate, null);
            int completeTaskCount = getTaskDailyStatsByDate(null, null, 1);
            int incompleteTaskCount = totalTaskCount - completeTaskCount;

            String date = localDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String msg = String.format("任务总数=%d，今日新增=%d，已完成=%d，未完成=%d —— 时间=%s",
                    totalTaskCount, addTaskCount, completeTaskCount, incompleteTaskCount, date);
            // 双通道：XxlJobHelper.log 进调度中心执行日志，log.info 进应用控制台
            XxlJobHelper.log(msg);
            log.info("[taskDailyStatsJob] {}", msg);
            // 12-18 结合场景：统计结果通过 MQ 异步分发给下游（通知/快照），
            // 发消息失败只告警不影响统计任务本身的成功状态（失败隔离）
            try {
                notifyPublisher.publish(totalTaskCount, addTaskCount, completeTaskCount, incompleteTaskCount, date);
            } catch (Exception ex) {
                log.warn("[taskDailyStatsJob] 统计通知投递失败（不影响统计结果）: {}", ex.getMessage());
                XxlJobHelper.log("统计通知投递失败（不影响统计结果）: {}", ex.getMessage());
            }
            XxlJobHelper.handleSuccess();
        } catch (Exception e) {
            XxlJobHelper.log("taskDailyStatsJob error: {}", e.getMessage());
            log.error("[taskDailyStatsJob] 执行失败", e);
            XxlJobHelper.handleFail(e.getMessage());
        }
    }

    /**
     * 按条件统计任务数：beginDate/endDate 限定 created_at 区间，status 限定完成状态。
     * 动态拼接 where，仅把非空条件加入参数列表，保证占位符与参数数量一一对应。
     */
    public int getTaskDailyStatsByDate(Date beginDate, Date endDate, Integer status) {
        StringBuilder sql = new StringBuilder("select count(*) from task where 1=1");
        List<Object> params = new ArrayList<>();
        if (beginDate != null) {
            sql.append(" and created_at >= ?");
            params.add(beginDate);
        }
        if (endDate != null) {
            sql.append(" and created_at < ?");
            params.add(endDate);
        }
        if (status != null) {
            sql.append(" and status = ?");
            params.add(status);
        }
        return jdbcTemplate.queryForObject(sql.toString(), Integer.class, params.toArray());
    }
}
