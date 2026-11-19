-- =====================================================================
-- 功能扩展迁移脚本（在已存在的 exam_platform 库上执行一次）
-- 包含：试卷最大作答次数 / 来源、题目收藏、消息通知、操作日志
-- =====================================================================
USE exam_platform;

-- 试卷：最大作答次数（allow_retake=1 时生效）与来源（0 教师组卷 1 学生自练）
ALTER TABLE paper
    ADD COLUMN max_attempts INT NOT NULL DEFAULT 1 COMMENT '最大作答次数（allow_retake=1 时生效）' AFTER allow_retake,
    ADD COLUMN source INT NOT NULL DEFAULT 0 COMMENT '来源：0 教师组卷 1 学生自练' AFTER status;

-- 题目收藏
CREATE TABLE IF NOT EXISTS question_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    student_id  BIGINT   NOT NULL COMMENT '学生 id（sys_user.id）',
    question_id BIGINT   NOT NULL COMMENT '题目 id（question.id）',
    create_time DATETIME DEFAULT NULL COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_question (student_id, question_id),
    KEY idx_student_id (student_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目收藏表';

-- 消息通知
CREATE TABLE IF NOT EXISTS notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id     BIGINT       NOT NULL COMMENT '接收用户 id（sys_user.id）',
    title       VARCHAR(128) NOT NULL COMMENT '标题',
    content     VARCHAR(512) DEFAULT NULL COMMENT '内容',
    type        INT          NOT NULL DEFAULT 3 COMMENT '类型：1 考试发布 2 成绩出炉 3 系统消息',
    biz_id      BIGINT       DEFAULT NULL COMMENT '关联业务 id（试卷 id / 答题记录 id）',
    is_read     INT          NOT NULL DEFAULT 0 COMMENT '是否已读：0 未读 1 已读',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息通知表';

-- 操作日志
CREATE TABLE IF NOT EXISTS operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id     BIGINT       DEFAULT NULL COMMENT '操作人 id',
    username    VARCHAR(64)  DEFAULT NULL COMMENT '操作人账号',
    method      VARCHAR(10)  NOT NULL COMMENT '请求方法',
    path        VARCHAR(255) NOT NULL COMMENT '请求路径',
    action      VARCHAR(128) DEFAULT NULL COMMENT '操作描述',
    ip          VARCHAR(64)  DEFAULT NULL COMMENT '客户端 IP',
    status      INT          DEFAULT NULL COMMENT 'HTTP 状态码',
    cost_ms     BIGINT       DEFAULT NULL COMMENT '耗时（毫秒）',
    create_time DATETIME     DEFAULT NULL COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';
