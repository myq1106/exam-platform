-- =====================================================================
-- 学习成长体系：签到打卡 / 积分流水 / 成就徽章 / 排行榜
-- 适用数据库：MySQL 8.0+
-- 说明：本脚本为「增量」脚本，仅包含成长体系相关的新表与初始化数据。
-- =====================================================================

USE exam_platform;

-- ---------------------------------------------------------------------
-- 1. 积分账户（每个用户一行）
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

-- ---------------------------------------------------------------------
-- 2. 积分流水
-- ---------------------------------------------------------------------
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

-- ---------------------------------------------------------------------
-- 3. 成就定义 / 用户成就
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS achievement;
CREATE TABLE achievement (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    code            VARCHAR(64)  NOT NULL COMMENT '成就编码（唯一）',
    name            VARCHAR(64)  NOT NULL COMMENT '成就名称',
    description     VARCHAR(255) DEFAULT NULL COMMENT '成就说明',
    icon            VARCHAR(16)  DEFAULT NULL COMMENT '图标（emoji）',
    condition_type  INT          NOT NULL COMMENT '达成条件类型：1 累计签到天数 2 连续签到天数 3 完成考试次数 4 单次最高分 5 累计积分 6 完成课时数',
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

-- ---------------------------------------------------------------------
-- 初始化成就
-- ---------------------------------------------------------------------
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
