-- =====================================================================
-- 智能学情与在线教学习题评测平台 · 完整建表 + 初始化数据脚本
-- 适用数据库：MySQL 8.0+
-- 说明：
--   1. 默认创建 exam_platform 数据库；若你的 application.properties
--      中数据源 URL 使用的是其它库名（如 pingce），请将下方 USE 语句
--      对应的库名改成一致。
--   2. 本脚本为「全量」脚本，已包含课程 / 作业 / 答疑 / 课程资料 /
--      多班级分发等全部扩展表，无需再手动执行 sql/upgrade_*.sql。
--   3. 三个内置账号的密码均为 123456（BCrypt 加密），可登录后修改。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS exam_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE exam_platform;

-- ---------------------------------------------------------------------
-- 1. 用户 / 角色 / 权限（RBAC）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户 id',
    username    VARCHAR(64)  NOT NULL COMMENT '账号',
    password    VARCHAR(128) NOT NULL COMMENT '密码（BCrypt 加密）',
    real_name   VARCHAR(64)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1 正常 0 禁用',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户表';

DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色 id',
    role_name   VARCHAR(64) NOT NULL COMMENT '角色名称',
    role_key    VARCHAR(32) NOT NULL COMMENT '角色标识：ADMIN/TEACHER/STUDENT',
    status      INT         NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 禁用',
    create_time DATETIME    DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME    DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_key (role_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

DROP TABLE IF EXISTS sys_permission;
CREATE TABLE sys_permission (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '权限 id',
    perm_name   VARCHAR(64) NOT NULL COMMENT '权限名称',
    perm_key    VARCHAR(64) NOT NULL COMMENT '权限标识，如 question:list',
    type        INT         NOT NULL DEFAULT 2 COMMENT '类型：1 菜单 2 接口',
    parent_id   BIGINT      DEFAULT NULL COMMENT '父权限 id',
    create_time DATETIME    DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME    DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_key (perm_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表';

DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
    id      BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id BIGINT NOT NULL COMMENT '用户 id',
    role_id BIGINT NOT NULL COMMENT '角色 id',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_role_id (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

DROP TABLE IF EXISTS sys_role_permission;
CREATE TABLE sys_role_permission (
    id            BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    role_id       BIGINT NOT NULL COMMENT '角色 id',
    permission_id BIGINT NOT NULL COMMENT '权限 id',
    PRIMARY KEY (id),
    KEY idx_role_id (role_id),
    KEY idx_permission_id (permission_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

-- ---------------------------------------------------------------------
-- 2. 课程 / 班级 / 知识点
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS course;
CREATE TABLE course (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '课程 id',
    name        VARCHAR(128) NOT NULL COMMENT '课程名称',
    description VARCHAR(512) DEFAULT NULL COMMENT '课程简介',
    teacher_id  BIGINT       NOT NULL COMMENT '任课教师 id',
    cover       VARCHAR(255) DEFAULT NULL COMMENT '封面图 URL',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1 已发布 0 未发布',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    deleted     INT          NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 已删除',
    PRIMARY KEY (id),
    KEY idx_teacher_id (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程表';

DROP TABLE IF EXISTS course_class;
CREATE TABLE course_class (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    course_id   BIGINT   NOT NULL COMMENT '课程 id（course.id）',
    class_id    BIGINT   NOT NULL COMMENT '班级 id（class_info.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_class (course_id, class_id),
    KEY idx_cc_class (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程-班级关联表';

DROP TABLE IF EXISTS class_info;
CREATE TABLE class_info (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '班级 id',
    class_name  VARCHAR(64)  NOT NULL COMMENT '班级名称',
    teacher_id  BIGINT       NOT NULL COMMENT '任课教师 id（sys_user.id）',
    description VARCHAR(255) DEFAULT NULL COMMENT '班级描述',
    invite_code VARCHAR(8)   DEFAULT NULL COMMENT '邀请码（6 位）',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1 正常 0 归档',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_invite_code (invite_code),
    KEY idx_teacher_id (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '班级信息表';

DROP TABLE IF EXISTS class_student;
CREATE TABLE class_student (
    id         BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    class_id   BIGINT NOT NULL COMMENT '班级 id',
    student_id BIGINT NOT NULL COMMENT '学生 id（sys_user.id）',
    PRIMARY KEY (id),
    KEY idx_class_id (class_id),
    KEY idx_student_id (student_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '班级-学生关联表';

DROP TABLE IF EXISTS knowledge_point;
CREATE TABLE knowledge_point (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '知识点 id',
    course_id   BIGINT       DEFAULT NULL COMMENT '所属课程 id（course.id）',
    name        VARCHAR(64)  NOT NULL COMMENT '知识点名称',
    parent_id   BIGINT       DEFAULT NULL COMMENT '父知识点 id，支持层级',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '章节排序',
    difficulty  INT          DEFAULT NULL COMMENT '难度 1~5',
    description VARCHAR(255) DEFAULT NULL COMMENT '章节说明',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_course_id (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '知识点表（兼作课程章节）';

-- ---------------------------------------------------------------------
-- 3. 题库
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS question;
CREATE TABLE question (
    id              BIGINT         NOT NULL AUTO_INCREMENT COMMENT '题目 id',
    title           TEXT           NOT NULL COMMENT '题干',
    question_type   INT            NOT NULL COMMENT '题型：1 单选 2 多选 3 简答',
    difficulty      INT            NOT NULL COMMENT '难度 1~5',
    knowledge_id    BIGINT         DEFAULT NULL COMMENT '关联知识点 id',
    options         TEXT           COMMENT '选项 JSON，客观题使用',
    standard_answer TEXT           COMMENT '参考答案，简答为参考解析',
    score           DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '题目分值',
    review_status   INT            NOT NULL DEFAULT 0 COMMENT '审核状态：0 待审核 1 已审核',
    creator_id      BIGINT         DEFAULT NULL COMMENT '创建教师 id',
    create_time     DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time     DATETIME       DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_knowledge_id (knowledge_id),
    KEY idx_creator_id (creator_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目表';

-- ---------------------------------------------------------------------
-- 4. 试卷
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS paper;
CREATE TABLE paper (
    id            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '试卷 id',
    paper_name    VARCHAR(128)   NOT NULL COMMENT '试卷名称',
    teacher_id    BIGINT         NOT NULL COMMENT '创建教师 id（sys_user.id）',
    class_id      BIGINT         NOT NULL COMMENT '主班级 id（兼容历史，多班级见 paper_class）',
    paper_type    INT            NOT NULL DEFAULT 1 COMMENT '试卷类型：1 练习 2 考试',
    start_time    DATETIME       DEFAULT NULL COMMENT '开放时间',
    end_time      DATETIME       DEFAULT NULL COMMENT '截止时间',
    limit_minutes INT            DEFAULT NULL COMMENT '限时分钟',
    allow_retake  INT            NOT NULL DEFAULT 0 COMMENT '是否允许重考：0 否 1 是',
    max_attempts  INT            NOT NULL DEFAULT 1 COMMENT '最大作答次数（allow_retake=1 时生效）',
    total_score   DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '总分',
    status        INT            NOT NULL DEFAULT 0 COMMENT '状态：0 未发布 1 已发布',
    source        INT            NOT NULL DEFAULT 0 COMMENT '来源：0 教师组卷 1 学生自练',
    create_time   DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time   DATETIME       DEFAULT NULL COMMENT '更新时间',
    deleted       INT            NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_teacher_id (teacher_id),
    KEY idx_class_id (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '试卷表';

DROP TABLE IF EXISTS paper_class;
CREATE TABLE paper_class (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    paper_id    BIGINT   NOT NULL COMMENT '试卷 id（paper.id）',
    class_id    BIGINT   NOT NULL COMMENT '班级 id（class_info.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_paper_class (paper_id, class_id),
    KEY idx_pc_class (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '试卷-班级关联表';

DROP TABLE IF EXISTS paper_question;
CREATE TABLE paper_question (
    id          BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    paper_id    BIGINT         NOT NULL COMMENT '试卷 id',
    question_id BIGINT         NOT NULL COMMENT '题目 id（question.id）',
    score       DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '该题在本卷的分值',
    sort_order  INT            NOT NULL DEFAULT 0 COMMENT '题目顺序',
    PRIMARY KEY (id),
    KEY idx_paper_id (paper_id),
    KEY idx_question_id (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '试卷-题目关联表';

-- ---------------------------------------------------------------------
-- 5. 答题与判分
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS exam_record;
CREATE TABLE exam_record (
    id               BIGINT         NOT NULL AUTO_INCREMENT COMMENT '答题记录 id',
    paper_id         BIGINT         NOT NULL COMMENT '试卷 id',
    student_id       BIGINT         NOT NULL COMMENT '学生 id（sys_user.id）',
    total_score      DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '总分（客观 + 已阅主观）',
    objective_score  DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '客观题得分',
    subjective_score DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '主观题得分（批阅后累计）',
    status           INT            NOT NULL DEFAULT 0 COMMENT '状态：0 待批阅 1 已完成',
    submit_time      DATETIME       DEFAULT NULL COMMENT '交卷时间',
    graded_time      DATETIME       DEFAULT NULL COMMENT '批阅完成时间',
    switch_count     INT            NOT NULL DEFAULT 0 COMMENT '考试中切屏 / 失焦次数（防作弊）',
    auto_submit      TINYINT        NOT NULL DEFAULT 0 COMMENT '是否因违规被强制交卷：0 否 1 是',
    create_time      DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time      DATETIME       DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_paper_id (paper_id),
    KEY idx_student_id (student_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答题记录（试卷作答）表';

DROP TABLE IF EXISTS exam_answer;
CREATE TABLE exam_answer (
    id              BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    record_id       BIGINT         NOT NULL COMMENT '答题记录 id（exam_record.id）',
    paper_id        BIGINT         NOT NULL COMMENT '试卷 id',
    question_id     BIGINT         NOT NULL COMMENT '题目 id',
    question_type   INT            NOT NULL COMMENT '题型（冗余，便于判分）',
    answer          TEXT           COMMENT '学生作答',
    standard_answer TEXT           COMMENT '提交时参考答案快照',
    full_score      DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '该题满分',
    score           DECIMAL(10, 2) DEFAULT NULL COMMENT '该题得分',
    is_correct      INT            DEFAULT NULL COMMENT '客观题判定：1 对 0 错，主观题为 NULL',
    status          INT            NOT NULL DEFAULT 0 COMMENT '判分状态：0 未判 1 已判',
    comment         VARCHAR(512)   DEFAULT NULL COMMENT '教师/AI 批阅评语（主观题）',
    sort_order      INT            NOT NULL DEFAULT 0 COMMENT '题目顺序',
    PRIMARY KEY (id),
    KEY idx_record_id (record_id),
    KEY idx_paper_id (paper_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '逐题作答明细表';

-- ---------------------------------------------------------------------
-- 6. 作业
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS homework;
CREATE TABLE homework (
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

DROP TABLE IF EXISTS homework_submission;
CREATE TABLE homework_submission (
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

-- ---------------------------------------------------------------------
-- 7. 课程资料 / 答疑讨论
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS course_material;
CREATE TABLE course_material (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_id   BIGINT       NOT NULL COMMENT '课程 id',
    title       VARCHAR(200) NOT NULL COMMENT '资料标题',
    description VARCHAR(500) DEFAULT NULL COMMENT '资料说明',
    file_name   VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_url    VARCHAR(500) NOT NULL COMMENT '文件访问地址',
    uploader_id BIGINT       NOT NULL COMMENT '上传人 id',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 删除',
    PRIMARY KEY (id),
    KEY idx_material_course (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程资料';

DROP TABLE IF EXISTS discussion;
CREATE TABLE discussion (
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

DROP TABLE IF EXISTS discussion_reply;
CREATE TABLE discussion_reply (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '回复 id',
    discussion_id BIGINT   NOT NULL COMMENT '主题 id',
    user_id       BIGINT   NOT NULL COMMENT '回复人 id',
    parent_id     BIGINT   DEFAULT NULL COMMENT '父回复 id（楼中楼），直接回复主题时为空',
    reply_to_user_id BIGINT DEFAULT NULL COMMENT '被回复用户 id',
    content       TEXT     NOT NULL COMMENT '回复内容',
    create_time   DATETIME DEFAULT NULL COMMENT '回复时间',
    PRIMARY KEY (id),
    KEY idx_discussion_id (discussion_id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答疑回复表';

-- ---------------------------------------------------------------------
-- 8. 收藏 / 通知 / 操作日志
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS question_favorite;
CREATE TABLE question_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    student_id  BIGINT   NOT NULL COMMENT '学生 id（sys_user.id）',
    question_id BIGINT   NOT NULL COMMENT '题目 id（question.id）',
    create_time DATETIME DEFAULT NULL COMMENT '收藏时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_question (student_id, question_id),
    KEY idx_student_id (student_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目收藏表';

DROP TABLE IF EXISTS notification;
CREATE TABLE notification (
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

DROP TABLE IF EXISTS operation_log;
CREATE TABLE operation_log (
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

-- ---------------------------------------------------------------------
-- 9. 课程课时 / 学习进度 / 学习时长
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

DROP TABLE IF EXISTS lesson_task;
CREATE TABLE lesson_task (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务 id',
    course_id       BIGINT       NOT NULL COMMENT '课程 id（course.id）',
    lesson_id       BIGINT       NOT NULL COMMENT '课时 id（course_lesson.id）',
    required        TINYINT      NOT NULL DEFAULT 1 COMMENT '是否必修：1 必修 0 选学',
    suggest_minutes INT          NOT NULL DEFAULT 0 COMMENT '建议学习时长（分钟）',
    deadline        DATETIME     DEFAULT NULL COMMENT '截止时间',
    sort_order      INT          NOT NULL DEFAULT 0 COMMENT '排序',
    create_time     DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time     DATETIME     DEFAULT NULL COMMENT '更新时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 已删除',
    PRIMARY KEY (id),
    KEY idx_task_course (course_id),
    KEY idx_task_lesson (lesson_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课时学习任务表';

DROP TABLE IF EXISTS study_plan;
CREATE TABLE study_plan (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '计划 id',
    user_id        BIGINT       NOT NULL COMMENT '学生 id（sys_user.id）',
    plan_date      DATE         NOT NULL COMMENT '计划日期',
    target_minutes INT          NOT NULL DEFAULT 0 COMMENT '目标学习时长（分钟）',
    remark         VARCHAR(255) DEFAULT NULL COMMENT '计划备注',
    create_time    DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time    DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_plan_user_date (user_id, plan_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学生学习计划表';

-- ---------------------------------------------------------------------
-- 10. 学习成长：积分账户 / 积分流水 / 成就
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS points_account;
CREATE TABLE points_account (
    id                  BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id             BIGINT   NOT NULL COMMENT '用户 id（sys_user.id）',
    points              INT      NOT NULL DEFAULT 0 COMMENT '累计积分（决定成长等级）',
    streak_days         INT      NOT NULL DEFAULT 0 COMMENT '当前连续签到天数',
    max_streak_days     INT      NOT NULL DEFAULT 0 COMMENT '历史最长连续签到天数',
    total_check_in_days INT      NOT NULL DEFAULT 0 COMMENT '累计签到天数',
    last_check_in_date  DATE     DEFAULT NULL COMMENT '最近一次签到日期',
    create_time         DATETIME DEFAULT NULL COMMENT '创建时间',
    update_time         DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_points_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分账户表';

DROP TABLE IF EXISTS points_log;
CREATE TABLE points_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id     BIGINT       NOT NULL COMMENT '用户 id（sys_user.id）',
    type        INT          NOT NULL COMMENT '类型：1 签到 2 完成考试 3 成绩奖励 4 练习 5 成就奖励 6 学习奖励 7 其它',
    points      INT          NOT NULL COMMENT '变动积分（可正可负）',
    description VARCHAR(255) DEFAULT NULL COMMENT '变动说明',
    biz_id      BIGINT       DEFAULT NULL COMMENT '关联业务 id',
    create_time DATETIME     DEFAULT NULL COMMENT '发生时间',
    PRIMARY KEY (id),
    KEY idx_log_user (user_id),
    KEY idx_log_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分流水表';

DROP TABLE IF EXISTS achievement;
CREATE TABLE achievement (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    code            VARCHAR(64)  NOT NULL COMMENT '成就编码（唯一）',
    name            VARCHAR(64)  NOT NULL COMMENT '成就名称',
    description     VARCHAR(255) DEFAULT NULL COMMENT '成就说明',
    icon            VARCHAR(16)  DEFAULT NULL COMMENT '图标（emoji）',
    condition_type  INT          NOT NULL COMMENT '达成条件类型：1 累计签到 2 连续签到 3 考试次数 4 最高分 5 累计积分 6 课时数',
    condition_value INT          NOT NULL COMMENT '达成阈值',
    reward_points   INT          NOT NULL DEFAULT 0 COMMENT '解锁奖励积分',
    create_time     DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time     DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_achievement_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '成就定义表';

DROP TABLE IF EXISTS user_achievement;
CREATE TABLE user_achievement (
    id             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    user_id        BIGINT   NOT NULL COMMENT '用户 id',
    achievement_id BIGINT   NOT NULL COMMENT '成就 id（achievement.id）',
    unlocked_time  DATETIME DEFAULT NULL COMMENT '解锁时间',
    create_time    DATETIME DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_achievement (user_id, achievement_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户成就表';

-- =====================================================================
-- 初始化数据
-- =====================================================================

-- 角色
INSERT INTO sys_role (id, role_name, role_key, status) VALUES
    (1, '平台管理员', 'ADMIN', 1),
    (2, '任课教师', 'TEACHER', 1),
    (3, '学生', 'STUDENT', 1);

-- 权限（接口级权限标识，用于 @PreAuthorize 的 hasAuthority 扩展）
INSERT INTO sys_permission (id, perm_name, perm_key, type, parent_id) VALUES
    (1, '题库查询', 'question:list', 2, NULL),
    (2, '题目创建', 'question:create', 2, NULL),
    (3, '题目修改', 'question:update', 2, NULL),
    (4, '题目删除', 'question:delete', 2, NULL),
    (5, '班级管理', 'class:manage', 2, NULL),
    (6, '试卷管理', 'paper:manage', 2, NULL),
    (7, '学生答题', 'answer:submit', 2, NULL),
    (8, '教师阅卷', 'answer:grade', 2, NULL),
    (9, '学情统计', 'statistics:view', 2, NULL),
    (10, '学习任务管理', 'lesson-task:manage', 2, NULL),
    (11, '学习计划', 'study-plan:use', 2, NULL),
    (12, '成绩导出', 'statistics:export', 2, NULL);

-- 用户（密码均为 123456，BCrypt 加密）
INSERT INTO sys_user (id, username, password, real_name, phone, email, status) VALUES
    (1, 'admin',    '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '平台管理员', '13800000001', 'admin@exam.com', 1),
    (2, 'teacher1', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '张老师', '13800000002', 'teacher1@exam.com', 1),
    (3, 'student1', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '李同学', '13800000003', 'student1@exam.com', 1),
    (4, 'student2', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '王同学', '13800000004', 'student2@exam.com', 1),
    (5, 'student3', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '赵同学', '13800000005', 'student3@exam.com', 1);

-- 用户-角色
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1), (2, 2), (3, 3), (4, 3), (5, 3);

-- 角色-权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10), (1, 11), (1, 12),
    (2, 1), (2, 2), (2, 3), (2, 4), (2, 5), (2, 6), (2, 8), (2, 9), (2, 10), (2, 12),
    (3, 7), (3, 11);

-- 班级
INSERT INTO class_info (id, class_name, teacher_id, description, invite_code, status) VALUES
    (1, '软件工程 1 班', 2, '2026 级软件工程专业', 'ABC123', 1);

INSERT INTO class_student (class_id, student_id) VALUES (1, 3), (1, 4), (1, 5);

-- 课程 + 课程-班级关联
INSERT INTO course (id, name, description, teacher_id, cover, status) VALUES
    (1, 'Java 程序设计', '面向对象编程、集合框架、数据库编程基础', 2, NULL, 1),
    (2, '数据结构', '线性表、树、图与常用算法，配套中国大学MOOC浙江大学《数据结构》', 2, NULL, 1),
    (3, '数据库原理', '关系模型、SQL、事务与数据库设计，配套中国大学MOOC《数据库系统概论》', 2, NULL, 1);

INSERT INTO course_class (course_id, class_id) VALUES (1, 1);

-- 知识点（挂到课程下，作为章节）
INSERT INTO knowledge_point (id, course_id, name, parent_id, sort_order, difficulty, description) VALUES
    (1, 1, 'Java 基础', NULL, 1, 1, '语法、关键字、面向对象特性'),
    (2, 1, '数据结构', NULL, 2, 2, '常见数据结构与算法'),
    (3, 1, '数据库原理', NULL, 3, 2, '关系数据库与 SQL');

-- 题目（review_status=1 已审核，creator_id=2 张老师）
INSERT INTO question (id, title, question_type, difficulty, knowledge_id, options, standard_answer, score, review_status, creator_id) VALUES
    (1, 'Java 中用于声明常量的关键字是？', 1, 1, 1,
     '[{"key":"A","text":"final"},{"key":"B","text":"static"},{"key":"C","text":"abstract"},{"key":"D","text":"volatile"}]',
     'A', 5, 1, 2),
    (2, '下列哪个集合类是线程安全的？', 1, 2, 2,
     '[{"key":"A","text":"ArrayList"},{"key":"B","text":"Vector"},{"key":"C","text":"HashMap"},{"key":"D","text":"LinkedList"}]',
     'B', 5, 1, 2),
    (3, '下面属于关系型数据库的有？（多选）', 2, 2, 3,
     '[{"key":"A","text":"MySQL"},{"key":"B","text":"Redis"},{"key":"C","text":"PostgreSQL"},{"key":"D","text":"MongoDB"}]',
     '["A","C"]', 10, 1, 2),
    (4, '请简述面向对象编程的三大特性。', 3, 2, 1, NULL, '封装、继承、多态', 20, 1, 2);

-- 扩充题目（便于智能组卷与学情分析演示，均已审核）
INSERT INTO question (id, title, question_type, difficulty, knowledge_id, options, standard_answer, score, review_status, creator_id) VALUES
    (5, 'Java 中用于定义接口的关键字是？', 1, 1, 1,
     '[{"key":"A","text":"interface"},{"key":"B","text":"class"},{"key":"C","text":"extends"},{"key":"D","text":"implements"}]',
     'A', 5, 1, 2),
    (6, '下列哪个排序算法平均时间复杂度为 O(n log n)？', 1, 3, 2,
     '[{"key":"A","text":"冒泡排序"},{"key":"B","text":"快速排序"},{"key":"C","text":"插入排序"},{"key":"D","text":"选择排序"}]',
     'B', 5, 1, 2),
    (7, 'SQL 中用于去重的关键字是？', 1, 1, 3,
     '[{"key":"A","text":"DISTINCT"},{"key":"B","text":"GROUP"},{"key":"C","text":"UNIQUE"},{"key":"D","text":"ORDER"}]',
     'A', 5, 1, 2),
    (8, '下面哪些属于 Java 集合框架的接口？（多选）', 2, 3, 1,
     '[{"key":"A","text":"List"},{"key":"B","text":"Set"},{"key":"C","text":"Map"},{"key":"D","text":"String"}]',
     '["A","B","C"]', 10, 1, 2),
    (9, '在数据库中，下面哪些属于事务的 ACID 特性？（多选）', 2, 2, 3,
     '[{"key":"A","text":"原子性"},{"key":"B","text":"一致性"},{"key":"C","text":"隔离性"},{"key":"D","text":"持久性"}]',
     '["A","B","C","D"]', 10, 1, 2),
    (10, '请简述栈（Stack）与队列（Queue）的区别。', 3, 3, 2, NULL, '栈是后进先出（LIFO），队列是先进先出（FIFO）', 15, 1, 2),
    (11, '请简述什么是数据库索引及其作用。', 3, 4, 3, NULL, '索引是对表中一列或多列排序的结构，用于加快查询速度，但会增加写入开销', 15, 1, 2),
    (12, '下面哪个数据结构采用先进先出（FIFO）？', 1, 4, 2,
     '[{"key":"A","text":"栈"},{"key":"B","text":"队列"},{"key":"C","text":"二叉树"},{"key":"D","text":"图"}]',
     'B', 5, 1, 2);

-- 扩充题目（按知识点×难度补齐覆盖，保证常见组卷筛选条件下有足够题目）
INSERT INTO question (id, title, question_type, difficulty, knowledge_id, options, standard_answer, score, review_status, creator_id) VALUES
    (13, '在关系数据库中，用来表示实体之间联系的是？', 1, 3, 3,
     '[{"key":"A","text":"属性"},{"key":"B","text":"关系"},{"key":"C","text":"域"},{"key":"D","text":"元组"}]',
     'B', 5, 1, 2),
    (14, '数据库系统的核心是？', 1, 3, 3,
     '[{"key":"A","text":"数据模型"},{"key":"B","text":"数据库管理系统"},{"key":"C","text":"数据库"},{"key":"D","text":"数据库管理员"}]',
     'B', 5, 1, 2),
    (15, '下列哪种范式要求消除非主属性对主键的部分函数依赖？', 1, 3, 3,
     '[{"key":"A","text":"第一范式"},{"key":"B","text":"第二范式"},{"key":"C","text":"第三范式"},{"key":"D","text":"BCNF"}]',
     'B', 5, 1, 2),
    (16, 'SQL 中用于实现参照完整性约束的关键字是？', 1, 3, 3,
     '[{"key":"A","text":"PRIMARY KEY"},{"key":"B","text":"FOREIGN KEY"},{"key":"C","text":"UNIQUE"},{"key":"D","text":"CHECK"}]',
     'B', 5, 1, 2),
    (17, '在数据库三级模式结构中，描述数据库全局逻辑结构的是？', 1, 3, 3,
     '[{"key":"A","text":"外模式"},{"key":"B","text":"模式"},{"key":"C","text":"内模式"},{"key":"D","text":"存储模式"}]',
     'B', 5, 1, 2),
    (18, '下列哪些属于数据库管理系统的功能？（多选）', 2, 3, 3,
     '[{"key":"A","text":"数据定义"},{"key":"B","text":"数据操纵"},{"key":"C","text":"数据控制"},{"key":"D","text":"数据字典管理"}]',
     '["A","B","C","D"]', 10, 1, 2),
    (19, '下列哪些是 NoSQL 数据库的特点？（多选）', 2, 3, 3,
     '[{"key":"A","text":"模式灵活"},{"key":"B","text":"支持分布式"},{"key":"C","text":"严格遵循 ACID"},{"key":"D","text":"水平扩展能力强"}]',
     '["A","B","D"]', 10, 1, 2),
    (20, '数据库并发控制可能带来的问题包括？（多选）', 2, 3, 3,
     '[{"key":"A","text":"丢失修改"},{"key":"B","text":"不可重复读"},{"key":"C","text":"读脏数据"},{"key":"D","text":"死锁"}]',
     '["A","B","C","D"]', 10, 1, 2),
    (21, '请简述数据库事务的 ACID 特性及其含义。', 3, 3, 3, NULL,
     '原子性（Atomicity）：事务中的操作要么全做，要么全不做；一致性（Consistency）：事务使数据库从一个一致状态变到另一个一致状态；隔离性（Isolation）：并发事务之间互不干扰；持久性（Durability）：事务提交后对数据的修改是永久的。', 15, 1, 2),
    (22, '请说明数据库索引的优缺点。', 3, 3, 3, NULL,
     '优点：加快查询速度、加速表与表之间的连接、减少分组和排序的时间。缺点：占用额外存储空间、降低插入/删除/更新的性能（需同步维护索引）。', 15, 1, 2),
    (23, 'Java 中实现线程同步的关键字是？', 1, 3, 1,
     '[{"key":"A","text":"volatile"},{"key":"B","text":"synchronized"},{"key":"C","text":"static"},{"key":"D","text":"final"}]',
     'B', 5, 1, 2),
    (24, 'Java 中 HashMap 在 JDK 1.8 之后底层数据结构是？', 1, 3, 1,
     '[{"key":"A","text":"数组+链表"},{"key":"B","text":"数组+红黑树"},{"key":"C","text":"数组+链表+红黑树"},{"key":"D","text":"链表+红黑树"}]',
     'C', 5, 1, 2),
    (25, '下列哪些排序算法是稳定的？（多选）', 2, 3, 2,
     '[{"key":"A","text":"冒泡排序"},{"key":"B","text":"快速排序"},{"key":"C","text":"归并排序"},{"key":"D","text":"插入排序"}]',
     '["A","C","D"]', 10, 1, 2);

-- 试卷（已发布）及其多班级关联、题目
INSERT INTO paper (id, paper_name, teacher_id, class_id, paper_type, start_time, end_time, limit_minutes, allow_retake, max_attempts, total_score, status, source, deleted) VALUES
    (1, 'Java 基础单元测验', 2, 1, 2, DATE_SUB(NOW(), INTERVAL 10 MINUTE), DATE_ADD(NOW(), INTERVAL 7 DAY), 120, 0, 1, 40.00, 1, 0, 0);

INSERT INTO paper_class (paper_id, class_id) VALUES (1, 1);

INSERT INTO paper_question (paper_id, question_id, score, sort_order) VALUES
    (1, 1, 5, 1),
    (1, 2, 5, 2),
    (1, 3, 10, 3),
    (1, 4, 20, 4);

-- 作业（已发布）
INSERT INTO homework (id, title, content, class_id, teacher_id, deadline, total_score, status) VALUES
    (1, '面向对象设计练习', '请用 Java 编写一个简单的图书管理系统类，并说明封装与继承的应用。', 1, 2, '2026-12-31 23:59:59', 100, 1);

-- 课程课时（挂在课程 1「Java 程序设计」下）
INSERT INTO course_lesson (course_id, knowledge_id, title, type, video_url, content, duration, sort_order, status) VALUES
    (1, 1, 'Java 基础导学：环境搭建与第一个程序', 2, NULL,
     '<h3>学习目标</h3><ul><li>理解 JDK、JRE、JVM 三者的区别与联系</li><li>完成 JDK 安装与环境变量配置</li><li>独立编写、编译并运行第一个 Java 程序</li></ul><h3>一、JDK、JRE 与 JVM</h3><p>JVM 是 Java 虚拟机，负责执行编译后的字节码，是 Java 实现跨平台的基石；JRE 是 Java 运行环境，包含 JVM 与核心类库，只能运行程序；JDK 是 Java 开发工具包，在 JRE 之上还提供 javac 编译器、javadoc 文档工具、jdb 调试器等。结论很简单：做开发装 JDK，只运行程序装 JRE 即可。</p><h3>二、安装 JDK</h3><ol><li>从 Oracle 官网或 OpenJDK 发行版下载对应操作系统的 JDK 安装包，建议选择 JDK 17 或更高版本。</li><li>运行安装程序，安装路径尽量不要包含空格和中文，例如安装到 D:/dev/jdk17。</li><li>安装完成后打开命令行，执行 java -version 与 javac -version，能输出版本号说明安装成功。</li></ol><h3>三、配置环境变量</h3><ul><li>新建系统变量 JAVA_HOME，值为 JDK 安装目录，例如 D:/dev/jdk17。</li><li>编辑 Path 变量，新增一项 %JAVA_HOME%/bin，让系统能找到 java 与 javac 命令。</li><li>重新打开命令行窗口使配置生效，再次执行 java -version 验证。</li></ul><h3>四、第一个 Java 程序</h3><p>新建文件 HelloWorld.java，注意文件名必须与类名完全一致，包括大小写：</p><pre>public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, Java!");
    }
}</pre><p>代码结构说明：public class 声明一个公开类；main 方法是程序入口，签名固定为 public static void main(String[] args)；System.out.println 向控制台输出一行文本。</p><h3>五、编译与运行</h3><ol><li>在文件所在目录打开命令行，执行 javac HelloWorld.java，生成 HelloWorld.class 字节码文件。</li><li>执行 java HelloWorld，注意这里不加 .class 后缀，控制台输出 Hello, Java! 即表示成功。</li></ol><h3>六、常见问题</h3><ul><li>提示 javac 不是内部或外部命令：Path 未配置正确，检查 %JAVA_HOME%/bin 是否加入。</li><li>提示找不到或无法加载主类：类名与文件名不一致，或运行时多写了 .class 后缀。</li><li>中文乱码：源码文件编码与控制台编码不一致，统一使用 UTF-8 即可。</li></ul><h3>七、小结</h3><p>本节完成了 Java 开发环境从零到可用的全过程。理解 JDK 与 JVM 的关系，掌握环境变量配置，能够独立写出并运行第一个程序，是后续学习面向对象、集合与数据库编程的前提。</p><h3>课后练习</h3><ul><li>修改程序，输出自己的姓名、班级与学号。</li><li>尝试故意写错类名或去掉分号，观察编译器的报错信息并理解其含义。</li></ul>', 0, 1, 1),
    (1, 1, '面向对象三大特性精讲', 1, 'https://www.icourse163.org/course/ZJU-1001541001', NULL, 52, 2, 1),
    (1, 2, '常用数据结构与算法入门', 1, 'https://www.icourse163.org/course/ZJU-93001', NULL, 61, 3, 1),
    (1, 3, '关系数据库与 SQL 基础', 2, NULL,
     '<h3>学习目标</h3><ul><li>理解关系数据库中的库、表、行、列等基本概念</li><li>掌握主键、外键与常用数据类型的使用场景</li><li>能够编写常用的查询与增删改语句，并理解事务的 ACID 特性</li></ul><h3>一、关系数据库基本概念</h3><p>关系数据库以二维表组织数据，一个数据库由若干张表组成，表与表之间通过主键和外键建立联系。本平台使用的 MySQL 就是典型的关系数据库，数据统一存放在 exam_platform 库中。</p><h3>二、表、行与列</h3><ul><li>表（Table）：同类数据的集合，例如用户表 sys_user、题目表 question。</li><li>行（Row）：一条完整记录，也称元组，例如一个具体的学生账号。</li><li>列（Column）：记录的一个属性，也称字段，例如用户名、手机号、创建时间。</li></ul><h3>三、主键与外键</h3><p>主键用于唯一标识一行记录，通常使用自增的 bigint 类型，例如用户表的 id。外键用于表达表之间的关联，例如班级学生表 class_student 中的 class_id 指向班级表，student_id 指向用户表。设计良好的表结构应当满足每一列不可再分、每行由主键唯一确定。</p><h3>四、常用数据类型</h3><ul><li>整数：int、bigint，用于 id、状态、数量等。</li><li>字符串：varchar(n)，用于账号、标题等长度有限的文本；text 用于题目解析、文章正文等长文本。</li><li>小数：decimal(m,n)，用于分数、正确率等需要精确计算的数值。</li><li>时间：datetime，用于创建时间、提交时间等。</li></ul><h3>五、SQL 语句分类</h3><ul><li>DDL 数据定义：create、alter、drop，用于建库建表与修改结构。</li><li>DML 数据操作：select、insert、update、delete，用于查询与增删改数据。</li><li>DCL 数据控制：grant、revoke，用于权限管理。</li><li>TCL 事务控制：begin、commit、rollback，用于保证一组操作的原子性。</li></ul><h3>六、查询数据</h3><p>查询是使用频率最高的操作，基本结构为 select 字段列表 from 表名 where 条件 order by 排序字段 limit 条数。例如查询题库中难度为 3 的单选题，按创建时间倒序取前 10 条：</p><pre>SELECT id, title, difficulty, create_time
FROM question
WHERE question_type = 1 AND difficulty = 3
ORDER BY create_time DESC
LIMIT 10;</pre><p>常用聚合函数包括 count 统计条数、avg 求平均分、max 与 min 求最值，配合 group by 可以实现按班级、按知识点分组统计。</p><h3>七、新增、修改与删除</h3><pre>INSERT INTO question (title, question_type, difficulty, create_time)
VALUES (示例题目, 1, 3, NOW());

UPDATE question SET difficulty = 4 WHERE id = 1;

DELETE FROM question WHERE id = 1;</pre><p>实际项目中更推荐使用逻辑删除，本平台的表普遍带有 deleted 字段，删除时只把标记置为 1，查询时自动过滤，避免误删造成数据无法恢复。</p><h3>八、事务与 ACID</h3><ul><li>原子性（Atomicity）：事务内的操作要么全部成功，要么全部回滚。</li><li>一致性（Consistency）：事务前后数据都满足业务约束。</li><li>隔离性（Isolation）：并发事务之间互不干扰。</li><li>持久性（Durability）：事务提交后数据永久保存。</li></ul><p>以学生交卷为例，需要同时写入答题记录、答题明细并更新试卷统计，这几步必须放在同一个事务中，任何一步失败都要整体回滚，否则会出现有记录无明细的脏数据。</p><h3>九、小结</h3><p>本节建立了关系数据库的整体认知：用表组织数据，用主键与外键表达关联，用 SQL 完成查询与维护，用事务保证一致性。后续学习 MyBatis-Plus 时，这些概念会直接对应到实体类、Mapper 与 Service 中。</p><h3>课后练习</h3><ul><li>写出查询某门课程全部知识点的 SQL 语句。</li><li>统计题库中每种题型的题目数量，并按数量从高到低排序。</li></ul>', 0, 4, 1);

-- 课程课时（课程 2「数据结构」、课程 3「数据库原理」，视频直达中国大学MOOC对应课程）
INSERT INTO course_lesson (course_id, knowledge_id, title, type, video_url, content, duration, sort_order, status) VALUES
    (2, NULL, '第1章 绪论与算法复杂度', 1, 'https://www.icourse163.org/course/ZJU-93001', NULL, 45, 1, 1),
    (2, NULL, '第2章 线性表、栈与队列', 1, 'https://www.icourse163.org/course/ZJU-93001', NULL, 52, 2, 1),
    (2, NULL, '第3章 树与二叉树', 1, 'https://www.icourse163.org/course/ZJU-93001', NULL, 60, 3, 1),
    (2, NULL, '第4章 图与最短路径', 1, 'https://www.icourse163.org/course/ZJU-93001', NULL, 58, 4, 1),
    (3, NULL, '第1章 数据库系统概述', 1, 'https://www.icourse163.org/course/0809RUC001A-488001', NULL, 40, 1, 1),
    (3, NULL, '第2章 关系数据库与 SQL', 1, 'https://www.icourse163.org/course/0809RUC001A-488001', NULL, 55, 2, 1),
    (3, NULL, '第3章 数据库安全与完整性', 1, 'https://www.icourse163.org/course/0809RUC001A-488001', NULL, 48, 3, 1),
    (3, NULL, '第4章 事务、并发控制与数据库设计', 1, 'https://www.icourse163.org/course/0809RUC001A-488001', NULL, 56, 4, 1);

-- 学习成长成就
INSERT INTO achievement (code, name, description, icon, condition_type, condition_value, reward_points) VALUES
    ('first_checkin', '初次签到', '完成第一次每日签到', '📅', 1, 1, 10),
    ('checkin_7',     '七日之约', '连续签到 7 天',       '🔥', 2, 7, 50),
    ('checkin_30',    '坚持一月', '连续签到 30 天',      '🏆', 2, 30, 200),
    ('first_exam',    '初试锋芒', '完成第一次考试',       '📝', 3, 1, 20),
    ('exam_10',       '身经百战', '完成 10 次考试',      '⚔️', 3, 10, 100),
    ('score_90',      '高分学霸', '单次考试成绩达到 90 分', '🌟', 4, 90, 200),
    ('learn_10',      '学富五车', '完成 10 个课时的学习',  '📚', 6, 10, 100),
    ('points_500',    '积分达人', '累计积分达到 500',     '💰', 5, 500, 50),
    ('points_2000',   '积分王者', '累计积分达到 2000',    '👑', 5, 2000, 300);
