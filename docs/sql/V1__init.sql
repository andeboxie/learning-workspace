-- 任务管理最小闭环：建库建表 + 测试数据
CREATE DATABASE IF NOT EXISTS task_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE task_db;

-- 用户表：结构先落地，登录功能延后（见功能清单-延后功能表）
CREATE TABLE IF NOT EXISTS `user` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(64)   NOT NULL COMMENT '用户名',
    `password_hash` VARCHAR(128)  NOT NULL COMMENT '密码哈希，禁止明文入库',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '用户表';

-- 任务表：最小闭环字段，外键暂不建；description 缺口记入 12-02 迭代
CREATE TABLE IF NOT EXISTS `task` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`    BIGINT      NOT NULL COMMENT '所属用户 id',
    `title`      VARCHAR(128) NOT NULL COMMENT '标题，必填',
    `status`     TINYINT     NOT NULL DEFAULT 0 COMMENT '0=未完成 1=已完成',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '任务表';

-- 测试数据：1 个用户 + 2 条任务
INSERT INTO `user` (`username`, `password_hash`)
VALUES ('linguangang', '$2a$10$placeholder_hash_not_a_real_password');

INSERT INTO `task` (`user_id`, `title`, `status`)
VALUES (1, '完成任务管理最小闭环建表', 0),
       (1, '跑通 GET /api/tasks 接口返回真实数据', 0);
