package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 验证码发送结果。
 *
 * @author exam
 */
@Data
public class CodeSendVO implements Serializable {

    /** 发送结果提示 */
    private String message;

    /** 开发模式下的验证码（生产环境不返回） */
    private String debugCode;

    /** 有效期（秒） */
    private long expireSeconds;
}
