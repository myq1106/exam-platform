package com.exam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志实体，对应表 operation_log。
 *
 * @author exam
 */
@Data
@TableName("operation_log")
public class OperationLog implements Serializable {

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 操作人 id */
    private Long userId;

    /** 操作人账号 */
    private String username;

    /** 请求方法 */
    private String method;

    /** 请求路径 */
    private String path;

    /** 操作描述 */
    private String action;

    /** 客户端 IP */
    private String ip;

    /** HTTP 状态码 */
    private Integer status;

    /** 耗时（毫秒） */
    private Long costMs;

    /** 操作时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
