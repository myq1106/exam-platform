-- =====================================================================
-- 在线视频课程学习：课程课时（视频/图文）/ 学习进度 / 学习时长流水
-- 适用数据库：MySQL 8.0+
-- 说明：本脚本为「增量」脚本，仅包含课程学习相关的新表与初始化数据。
-- =====================================================================

USE exam_platform;

-- ---------------------------------------------------------------------
-- 1. 课程课时（学习内容）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS course_lesson;
CREATE TABLE course_lesson (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '课时 id',
    course_id    BIGINT       NOT NULL COMMENT '课程 id（course.id）',
    knowledge_id BIGINT       DEFAULT NULL COMMENT '关联知识点/章节 id（knowledge_point.id，可空）',
    title        VARCHAR(200) NOT NULL COMMENT '课时标题',
    type         INT          NOT NULL DEFAULT 1 COMMENT '类型：1 视频 2 图文',
    video_url    VARCHAR(500) DEFAULT NULL COMMENT '视频地址（type=1）',
    content      TEXT         COMMENT '图文内容（type=2）',
    duration     INT          NOT NULL DEFAULT 0 COMMENT '视频时长（秒，type=1）',
    sort_order   INT          NOT NULL DEFAULT 0 COMMENT '排序',
    status       INT          NOT NULL DEFAULT 0 COMMENT '状态：1 已发布 0 草稿',
    create_time  DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time  DATETIME     DEFAULT NULL COMMENT '更新时间',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 已删除',
    PRIMARY KEY (id),
    KEY idx_lesson_course (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程课时表';

-- ---------------------------------------------------------------------
-- 2. 学习进度（用户 × 课时）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS learning_progress;
CREATE TABLE learning_progress (
    id              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id         BIGINT   NOT NULL COMMENT '用户 id（sys_user.id）',
    course_id       BIGINT   NOT NULL COMMENT '课程 id',
    lesson_id       BIGINT   NOT NULL COMMENT '课时 id（course_lesson.id）',
    progress        INT      NOT NULL DEFAULT 0 COMMENT '学习进度 0~100',
    status          INT      NOT NULL DEFAULT 0 COMMENT '状态：0 未开始 1 学习中 2 已完成',
    position_seconds INT     NOT NULL DEFAULT 0 COMMENT '上次播放位置（秒），用于断点续播',
    last_study_time DATETIME DEFAULT NULL COMMENT '最近学习时间',
    create_time     DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time     DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_progress_user_lesson (user_id, lesson_id),
    KEY idx_progress_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学习进度表';

-- ---------------------------------------------------------------------
-- 3. 学习时长流水（按日聚合统计）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS study_duration_log;
CREATE TABLE study_duration_log (
    id               BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id          BIGINT   NOT NULL COMMENT '用户 id',
    course_id        BIGINT   DEFAULT NULL COMMENT '课程 id',
    lesson_id        BIGINT   DEFAULT NULL COMMENT '课时 id',
    duration_seconds INT      NOT NULL DEFAULT 0 COMMENT '本次学习时长（秒）',
    study_date       DATE     DEFAULT NULL COMMENT '学习日期',
    create_time      DATETIME DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_duration_user_date (user_id, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学习时长流水表';

-- ---------------------------------------------------------------------
-- 初始化课时（挂在课程 1「Java 程序设计」下）
-- ---------------------------------------------------------------------
INSERT INTO course_lesson (course_id, knowledge_id, title, type, video_url, content, duration, sort_order, status) VALUES
    (1, 1, 'Java 基础导学：环境搭建与第一个程序', 2, NULL,
     '<p>本节介绍 JDK 的安装与第一个 Java 程序的编写，帮助零基础同学快速上手。</p><ul><li>安装 JDK 并配置环境变量</li><li>理解 javac 与 java 命令</li><li>编写并运行 Hello World</li></ul>', 0, 1, 1),
    (1, 1, '面向对象三大特性精讲', 1, 'https://media.w3.org/2010/05/sintel/trailer.mp4', NULL, 52, 2, 1),
    (1, 2, '常用数据结构与算法入门', 1, 'https://media.w3.org/2010/05/sintel/trailer.mp4', NULL, 61, 3, 1),
    (1, 3, '关系数据库与 SQL 基础', 2, NULL,
     '<p>掌握关系数据库基本概念与常用 SQL 语句。</p><ul><li>表、行、列与主外键</li><li>SELECT / INSERT / UPDATE / DELETE</li><li>事务与 ACID</li></ul>', 0, 4, 1);
