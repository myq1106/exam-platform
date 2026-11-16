-- =====================================================================
-- 智能学情与在线教学习题评测平台 · 建表 + 初始化数据脚本
-- 适用数据库：MySQL 8.0+
-- 说明：
--   1. 默认创建 exam_platform 数据库；若你的 application.properties
--      中数据源 URL 使用的是其它库名（如 pingce），请将下方 USE 语句
--      对应的库名改成一致。
--   2. 三个内置账号的密码均为 123456（BCrypt 加密），可登录后修改。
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
-- 2. 班级 / 知识点 / 题库
-- ---------------------------------------------------------------------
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
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '知识点 id',
    name        VARCHAR(64) NOT NULL COMMENT '知识点名称',
    parent_id   BIGINT      DEFAULT NULL COMMENT '父知识点 id，支持层级',
    difficulty  INT         DEFAULT NULL COMMENT '难度 1~5',
    create_time DATETIME    DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME    DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '知识点表';

DROP TABLE IF EXISTS question;
CREATE TABLE question (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '题目 id',
    title           TEXT          NOT NULL COMMENT '题干',
    question_type   INT           NOT NULL COMMENT '题型：1 单选 2 多选 3 简答',
    difficulty      INT           NOT NULL COMMENT '难度 1~5',
    knowledge_id    BIGINT        DEFAULT NULL COMMENT '关联知识点 id',
    options         TEXT          COMMENT '选项 JSON，客观题使用',
    standard_answer TEXT          COMMENT '参考答案，简答为参考解析',
    score           DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '题目分值',
    review_status   INT           NOT NULL DEFAULT 0 COMMENT '审核状态：0 待审核 1 已审核',
    creator_id      BIGINT        DEFAULT NULL COMMENT '创建教师 id',
    create_time     DATETIME      DEFAULT NULL COMMENT '创建时间',
    update_time     DATETIME      DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_knowledge_id (knowledge_id),
    KEY idx_creator_id (creator_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目表';

-- ---------------------------------------------------------------------
-- 3. 试卷
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS paper;
CREATE TABLE paper (
    id            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '试卷 id',
    paper_name    VARCHAR(128)   NOT NULL COMMENT '试卷名称',
    teacher_id    BIGINT         NOT NULL COMMENT '创建教师 id（sys_user.id）',
    class_id      BIGINT         NOT NULL COMMENT '发布到的班级 id（class_info.id）',
    paper_type    INT            NOT NULL DEFAULT 1 COMMENT '试卷类型：1 练习 2 考试',
    start_time    DATETIME       DEFAULT NULL COMMENT '开放时间',
    end_time      DATETIME       DEFAULT NULL COMMENT '截止时间',
    limit_minutes INT            DEFAULT NULL COMMENT '限时分钟',
    allow_retake  INT            NOT NULL DEFAULT 0 COMMENT '是否允许重考：0 否 1 是',
    total_score   DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '总分',
    status        INT            NOT NULL DEFAULT 0 COMMENT '状态：0 未发布 1 已发布',
    create_time   DATETIME       DEFAULT NULL COMMENT '创建时间',
    update_time   DATETIME       DEFAULT NULL COMMENT '更新时间',
    deleted       INT            NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_teacher_id (teacher_id),
    KEY idx_class_id (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '试卷表';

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
-- 4. 答题与判分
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
    sort_order      INT            NOT NULL DEFAULT 0 COMMENT '题目顺序',
    PRIMARY KEY (id),
    KEY idx_record_id (record_id),
    KEY idx_paper_id (paper_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '逐题作答明细表';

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
    (9, '学情统计', 'statistics:view', 2, NULL);

-- 用户（密码均为 123456，BCrypt 加密）
INSERT INTO sys_user (id, username, password, real_name, phone, status) VALUES
    (1, 'admin',    '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '平台管理员', '13800000001', 1),
    (2, 'teacher1', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '张老师', '13800000002', 1),
    (3, 'student1', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '李同学', '13800000003', 1),
    (4, 'student2', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '王同学', '13800000004', 1),
    (5, 'student3', '$2a$10$5Psm0eoBJ7KmmpGZBWhwQ.NirjBIsK4NFIgHrzaCOGrfyBdWMnTIO', '赵同学', '13800000005', 1);

-- 用户-角色
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1), (2, 2), (3, 3), (4, 3), (5, 3);

-- 角色-权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9),
    (2, 1), (2, 2), (2, 3), (2, 4), (2, 5), (2, 6), (2, 8), (2, 9),
    (3, 7);

-- 知识点
INSERT INTO knowledge_point (id, name, parent_id, difficulty) VALUES
    (1, 'Java 基础', NULL, 1),
    (2, '数据结构', NULL, 2),
    (3, '数据库原理', NULL, 2);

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

-- 班级 + 学生关联
INSERT INTO class_info (id, class_name, teacher_id, description, invite_code, status) VALUES
    (1, '软件工程 1 班', 2, '2026 级软件工程专业', 'ABC123', 1);

INSERT INTO class_student (class_id, student_id) VALUES (1, 3), (1, 4), (1, 5);

-- 试卷（已发布）
INSERT INTO paper (id, paper_name, teacher_id, class_id, paper_type, start_time, end_time, limit_minutes, allow_retake, total_score, status, deleted) VALUES
    (1, 'Java 基础单元测验', 2, 1, 2, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 60, 0, 40.00, 1, 0);

INSERT INTO paper_question (paper_id, question_id, score, sort_order) VALUES
    (1, 1, 5, 1),
    (1, 2, 5, 2),
    (1, 3, 10, 3),
    (1, 4, 20, 4);
