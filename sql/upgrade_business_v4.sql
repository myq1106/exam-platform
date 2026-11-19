-- =====================================================================
-- 业务扩展：课程资料库
-- 执行方式：mysql -uroot -p1234 exam_platform < sql/upgrade_business_v4.sql
-- =====================================================================
CREATE TABLE IF NOT EXISTS course_material (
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
