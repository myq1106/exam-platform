package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程资料。
 *
 * @author exam
 */
@Data
@TableName("course_material")
public class CourseMaterial implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课程 id */
    private Long courseId;

    /** 资料标题 */
    private String title;

    /** 资料说明 */
    private String description;

    /** 原始文件名 */
    private String fileName;

    /** 文件访问地址 */
    private String fileUrl;

    /** 上传人 id */
    private Long uploaderId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
