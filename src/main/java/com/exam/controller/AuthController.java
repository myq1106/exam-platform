package com.exam.controller;

import com.exam.dto.req.AuthCodeSendReq;
import com.exam.dto.req.BindContactReq;
import com.exam.dto.req.ChangePasswordReq;
import com.exam.dto.req.CodeLoginReq;
import com.exam.dto.req.LoginReq;
import com.exam.dto.req.PasswordForgotReq;
import com.exam.dto.req.RegisterReq;
import com.exam.dto.resp.LoginResp;
import com.exam.service.AuthService;
import com.exam.service.CaptchaService;
import com.exam.util.Result;
import com.exam.vo.CaptchaVO;
import com.exam.vo.CodeSendVO;
import com.exam.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录、当前用户信息、退出登录。
 *
 * @author exam
 */
@Tag(name = "认证管理")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    /**
     * 获取图形验证码。
     */
    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.success(captchaService.generate());
    }

    /**
     * 用户登录，返回 JWT token。
     */
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginResp> login(@Validated @RequestBody LoginReq req) {
        return Result.success(authService.login(req));
    }

    /**
     * 手机号/邮箱验证码登录。
     */
    @Operation(summary = "验证码登录")
    @PostMapping("/login/code")
    public Result<LoginResp> loginByCode(@Validated @RequestBody CodeLoginReq req) {
        return Result.success(authService.loginByCode(req));
    }

    /**
     * 发送手机/邮箱验证码。
     */
    @Operation(summary = "发送验证码")
    @PostMapping("/code/send")
    public Result<CodeSendVO> sendCode(@Validated @RequestBody AuthCodeSendReq req) {
        return Result.success(authService.sendCode(req));
    }

    /**
     * 教师/学生注册。
     */
    @Operation(summary = "教师/学生注册")
    @PostMapping("/register")
    public Result<Void> register(@Validated @RequestBody RegisterReq req) {
        authService.register(req);
        return Result.success();
    }

    /**
     * 忘记密码：验证码校验通过后重置。
     */
    @Operation(summary = "忘记密码")
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Validated @RequestBody PasswordForgotReq req) {
        authService.resetPassword(req);
        return Result.success();
    }

    /**
     * 获取当前登录用户信息。
     */
    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(authService.getCurrentUser());
    }

    /**
     * 修改当前账号密码。
     */
    @Operation(summary = "修改密码")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/password/change")
    public Result<Void> changePassword(@Validated @RequestBody ChangePasswordReq req) {
        authService.changePassword(req);
        return Result.success();
    }

    /**
     * 绑定或更换手机号/邮箱（需验证码）。
     */
    @Operation(summary = "绑定手机号/邮箱")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/contact/bind")
    public Result<UserVO> bindContact(@Validated @RequestBody BindContactReq req) {
        return Result.success(authService.bindContact(req));
    }

    /**
     * 退出登录（JWT 无状态，前端删除本地 token 即可）。
     */
    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }
}
