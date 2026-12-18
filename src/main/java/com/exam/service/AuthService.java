package com.exam.service;

import com.exam.dto.req.AuthCodeSendReq;
import com.exam.dto.req.BindContactReq;
import com.exam.dto.req.ChangePasswordReq;
import com.exam.dto.req.CodeLoginReq;
import com.exam.dto.req.LoginReq;
import com.exam.dto.req.PasswordForgotReq;
import com.exam.dto.req.RegisterReq;
import com.exam.dto.resp.LoginResp;
import com.exam.vo.CodeSendVO;
import com.exam.vo.UserVO;

/**
 * 认证 Service：密码登录、验证码登录、注册、找回密码、当前用户信息。
 *
 * @author exam
 */
public interface AuthService {

    /**
     * 账号密码登录：校验账号密码，签发 JWT。
     *
     * @param req 登录入参
     * @return 登录结果（token + 用户信息）
     */
    LoginResp login(LoginReq req);

    /**
     * 手机号/邮箱验证码登录。
     *
     * @param req 验证码登录入参
     * @return 登录结果（token + 用户信息）
     */
    LoginResp loginByCode(CodeLoginReq req);

    /**
     * 发送验证码（登录或找回密码场景）。
     *
     * @param req 发送入参
     * @return 发送结果
     */
    CodeSendVO sendCode(AuthCodeSendReq req);

    /**
     * 找回密码：验证码校验通过后重置密码。
     *
     * @param req 重置入参
     */
    void resetPassword(PasswordForgotReq req);

    /**
     * 教师/学生注册，手机号与邮箱可选绑定。
     *
     * @param req 注册入参
     */
    void register(RegisterReq req);

    /**
     * 获取当前登录用户信息。
     */
    UserVO getCurrentUser();

    /**
     * 修改当前账号密码。
     *
     * @param req 原密码 + 新密码
     */
    void changePassword(ChangePasswordReq req);

    /**
     * 绑定/更换当前账号的手机号或邮箱。
     *
     * @param req 绑定方式、目标与验证码
     * @return 更新后的用户信息
     */
    UserVO bindContact(BindContactReq req);
}
