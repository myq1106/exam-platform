package com.exam.service;

import com.exam.vo.CaptchaVO;

/**
 * 图形验证码服务。
 *
 * @author exam
 */
public interface CaptchaService {

    /**
     * 生成验证码（图片 + 唯一标识）。
     */
    CaptchaVO generate();

    /**
     * 校验验证码，校验后立即失效。
     *
     * @param captchaId 验证码标识
     * @param code      用户输入
     */
    void verify(String captchaId, String code);
}
