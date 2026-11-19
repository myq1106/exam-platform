package com.exam.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 图形验证码展示对象。
 *
 * @author exam
 */
@Data
public class CaptchaVO implements Serializable {

    /** 验证码标识，登录时回传 */
    private String captchaId;

    /** 验证码图片（data:image/png;base64,...） */
    private String image;
}
