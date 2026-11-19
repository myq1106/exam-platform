-- =====================================================================
-- 平台功能扩展 V2：课程 / 作业 / 答疑
-- 在已存在的 exam_platform 库上执行一次
-- =====================================================================
USE exam_platform;

-- 课程
CREATE TABLE IF NOT EXISTS course (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '课程 id',
    name        VARCHAR(128) NOT NULL COMMENT '课程名称',
    description VARCHAR(512) DEFAULT NULL COMMENT '课程简介',
    teacher_id  BIGINT       NOT NULL COMMENT '任课教师 id',
    cover       VARCHAR(255) DEFAULT NULL COMMENT '封面图 URL',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1 已发布 0 未发布',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    deleted     INT          NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_teacher_id (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程表';

-- 知识点挂到课程下，并补充排序 / 说明，作为课程章节使用
ALTER TABLE knowledge_point
    ADD COLUMN course_id BIGINT DEFAULT NULL COMMENT '所属课程 id' AFTER id,
    ADD COLUMN sort_order INT NOT NULL DEFAULT 0 COMMENT '章节排序' AFTER parent_id,
    ADD COLUMN description VARCHAR(255) DEFAULT NULL COMMENT '章节说明' AFTER difficulty;
ALTER TABLE knowledge_point ADD KEY idx_course_id (course_id);

-- 作业
CREATE TABLE IF NOT EXISTS homework (
    id          BIGINT         NOT NULL AUTO_INCREMENT COMMENT '作业 id',
    title       VARCHAR(128)   NOT NULL COMMENT '作业标题',
    content     TEXT           COMMENT '作业要求',
    class_id    BIGINT         NOT NULL COMMENT '发布班级 id',
    teacher_id  BIGINT         NOT NULL COMMENT '发布教师 id',
    deadline    DATETIME       DEFAULT NULL COMMENT '截止时间',
    total_score DECIMAL(10, 2) NOT NULL DEFAULT 100 COMMENT '满分',
    status      INT            NOT NULL DEFAULT 0 COMMENT '状态：0 草稿 1 已发布 2 已截止',
    create_time DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME       DEFAULT NULL COMMENT '更新时间',
    deleted     INT            NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_class_id (class_id),
    KEY idx_teacher_id (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '作业表';

CREATE TABLE IF NOT EXISTS homework_submission (
    id             BIGINT         NOT NULL AUTO_INCREMENT COMMENT '提交 id',
    homework_id    BIGINT         NOT NULL COMMENT '作业 id',
    student_id     BIGINT         NOT NULL COMMENT '学生 id',
    content        TEXT           COMMENT '作答内容',
    attachment_url VARCHAR(255)   DEFAULT NULL COMMENT '附件 URL',
    score          DECIMAL(10, 2) DEFAULT NULL COMMENT '得分',
    comment        VARCHAR(512)   DEFAULT NULL COMMENT '教师评语',
    status         INT            NOT NULL DEFAULT 0 COMMENT '状态：0 待批改 1 已批改',
    submit_time    DATETIME       DEFAULT NULL COMMENT '提交时间',
    grade_time     DATETIME       DEFAULT NULL COMMENT '批改时间',
    create_time    DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time    DATETIME       DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_homework_student (homework_id, student_id),
    KEY idx_student_id (student_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '作业提交表';

-- 答疑讨论
CREATE TABLE IF NOT EXISTS discussion (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主题 id',
    title       VARCHAR(160) NOT NULL COMMENT '标题',
    content     TEXT         NOT NULL COMMENT '内容',
    user_id     BIGINT       NOT NULL COMMENT '发起人 id',
    course_id   BIGINT       DEFAULT NULL COMMENT '关联课程 id',
    status      INT          NOT NULL DEFAULT 0 COMMENT '状态：0 讨论中 1 已解决',
    reply_count INT          NOT NULL DEFAULT 0 COMMENT '回复数',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_course_id (course_id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答疑主题表';

CREATE TABLE IF NOT EXISTS discussion_reply (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '回复 id',
    discussion_id BIGINT   NOT NULL COMMENT '主题 id',
    user_id       BIGINT   NOT NULL COMMENT '回复人 id',
    content       TEXT     NOT NULL COMMENT '回复内容',
    create_time   DATETIME DEFAULT NULL COMMENT '回复时间',
    PRIMARY KEY (id),
    KEY idx_discussion_id (discussion_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答疑回复表';
