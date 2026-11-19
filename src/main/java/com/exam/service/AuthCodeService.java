package com.exam.service;

import com.exam.vo.CodeSendVO;

/**
 * 手机/邮箱验证码服务。
 *
 * @author exam
 */
public interface AuthCodeService {

    /**
     * 发送验证码。
     *
     * @param scene   LOGIN 登录 / RESET 找回密码
     * @param channel SMS 手机号 / EMAIL 邮箱
     * @param target  手机号或邮箱
     */
    CodeSendVO send(String scene, String channel, String target);

    /**
     * 校验验证码，校验通过后立即失效。
     */
    void verify(String scene, String channel, String target, String code);
}
