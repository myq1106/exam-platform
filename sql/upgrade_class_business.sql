-- ---------------------------------------------------------------------
-- 班级业务增强：课程-班级关联、试卷-班级多班级分发
-- 执行方式：mysql -uroot -p1234 exam_platform < upgrade_class_business.sql
-- ---------------------------------------------------------------------

-- 课程与班级多对多：一门课程可以由多个班级修读；未关联任何班级视为全校公开课
CREATE TABLE IF NOT EXISTS course_class (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    course_id   BIGINT NOT NULL COMMENT '课程 id（course.id）',
    class_id    BIGINT NOT NULL COMMENT '班级 id（class_info.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_class (course_id, class_id),
    KEY idx_cc_class (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程-班级关联表';

-- 试卷与班级多对多：一份试卷可同时发给多个班级
CREATE TABLE IF NOT EXISTS paper_class (
    id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 id',
    paper_id    BIGINT NOT NULL COMMENT '试卷 id（paper.id）',
    class_id    BIGINT NOT NULL COMMENT '班级 id（class_info.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_paper_class (paper_id, class_id),
    KEY idx_pc_class (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '试卷-班级关联表';

-- 历史数据回填：原有试卷的 class_id 同步到 paper_class
INSERT IGNORE INTO paper_class (paper_id, class_id)
SELECT id, class_id FROM paper
WHERE class_id IS NOT NULL AND class_id > 0 AND deleted = 0;
