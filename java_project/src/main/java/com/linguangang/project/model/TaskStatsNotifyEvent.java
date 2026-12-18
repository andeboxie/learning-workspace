package com.linguangang.project.model;

import java.time.LocalDateTime;

/**
 * 任务统计通知事件（12-18 结合场景）：定时任务统计完成后投递 MQ，
 * 下游消费者据此发通知/写快照，统计任务本身不关心通知怎么发。
 */
public record TaskStatsNotifyEvent(
        int total, // 任务总数
        int addedToday, // 今日新增
        int completed, // 已完成
        int incomplete, // 未完成
        String statDate, // 统计日期 yyyy-MM-dd
        LocalDateTime occurredAt // 统计发生时间（生产者时钟）
) {
}