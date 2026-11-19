-- =====================================================================
-- 认证增强：邮箱字段（支持邮箱登录、忘记密码校验）
-- 执行方式：mysql -uroot -p1234 exam_platform < sql/upgrade_auth_v3.sql
-- =====================================================================
ALTER TABLE sys_user
    ADD COLUMN email VARCHAR(100) DEFAULT NULL COMMENT '邮箱' AFTER phone;

UPDATE sys_user SET email = 'admin@exam.com'    WHERE username = 'admin';
UPDATE sys_user SET email = 'teacher1@exam.com' WHERE username = 'teacher1';
UPDATE sys_user SET email = 'student1@exam.com' WHERE username = 'student1';
