USE task_db;
UPDATE task SET title = '完成任务管理最小闭环建表' WHERE id IN (1, 3);
UPDATE task SET title = '跑通 GET /api/tasks 接口返回真实数据' WHERE id IN (2, 4);