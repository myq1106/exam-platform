-- =====================================================================
-- AI 主观题智能评分：exam_answer 新增批阅评语列
-- 执行方式：mysql -uroot -p1234 exam_platform < sql/upgrade_ai_grading_v5.sql
-- 说明：仅对已存在的库执行；全新安装请直接使用 sql/schema.sql（已包含此列）
-- =====================================================================
USE exam_platform;

ALTER TABLE exam_answer
    ADD COLUMN comment VARCHAR(512) DEFAULT NULL COMMENT '教师/AI 批阅评语（主观题）' AFTER status;
