package com.exam.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.dto.LoginUser;
import com.exam.dto.req.AuthCodeSendReq;
import com.exam.dto.req.BindContactReq;
import com.exam.dto.req.ChangePasswordReq;
import com.exam.dto.req.CodeLoginReq;
import com.exam.dto.req.LoginReq;
import com.exam.dto.req.PasswordForgotReq;
import com.exam.dto.req.RegisterReq;
import com.exam.dto.resp.LoginResp;
import com.exam.entity.SysRole;
import com.exam.entity.SysUser;
import com.exam.entity.SysUserRole;
import com.exam.exception.BusinessException;
import com.exam.mapper.SysPermissionMapper;
import com.exam.mapper.SysRoleMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.mapper.SysUserRoleMapper;
import com.exam.service.AuthCodeService;
import com.exam.service.AuthService;
import com.exam.service.CaptchaService;
import com.exam.util.JwtUtil;
import com.exam.util.SecurityUtil;
import com.exam.vo.CodeSendVO;
import com.exam.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 认证 Service 实现。
 *
 * <p>支持账号密码登录、手机/邮箱验证码登录、注册以及验证码找回密码。</p>
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final CaptchaService captchaService;
    private final AuthCodeService authCodeService;
    private final PasswordEncoder passwordEncoder;

    /** 登录是否开启图形验证码 */
    @Value("${exam.login.captcha-enabled:true}")
    private boolean captchaEnabled;

    @Override
    public LoginResp login(LoginReq req) {
        // 图形验证码校验（开启时）
        if (captchaEnabled) {
            captchaService.verify(req.getCaptchaId(), req.getCaptchaCode());
        }

        // 支持账号 / 手机号 / 邮箱三种方式登录，统一解析为账号后交给 Spring Security 认证
        SysUser user = findByAccount(StrUtil.trim(req.getUsername()));
        if (user == null) {
            throw new BadCredentialsException("账号或密码错误");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getUsername(), req.getPassword()));
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();

        String token = jwtUtil.generateToken(loginUser.getUsername(), loginUser.getUser().getId(),
                loginUser.getRoles(), loginUser.getPermissions());

        LoginResp resp = new LoginResp();
        resp.setToken(token);
        resp.setUser(toUserVO(loginUser));
        return resp;
    }

    @Override
    public LoginResp loginByCode(CodeLoginReq req) {
        String channel = normalizeChannel(req.getChannel());
        String target = StrUtil.trim(req.getTarget());
        validateTarget(channel, target);

        SysUser user = findByChannel(channel, target);
        if (user == null) {
            throw new BadCredentialsException("该手机号/邮箱尚未绑定账号");
        }
        assertEnabled(user);
        authCodeService.verify("LOGIN", channel, target, req.getCode());
        return buildLoginResp(user);
    }

    @Override
    public CodeSendVO sendCode(AuthCodeSendReq req) {
        String scene = StrUtil.trim(req.getScene()).toUpperCase();
        String channel = normalizeChannel(req.getChannel());
        String target = StrUtil.trim(req.getTarget());
        validateTarget(channel, target);

        if ("LOGIN".equals(scene)) {
            SysUser user = findByChannel(channel, target);
            if (user == null) {
                throw new BusinessException("该手机号/邮箱尚未绑定账号，请先注册或使用账号密码登录");
            }
            assertEnabled(user);
        } else if ("RESET".equals(scene)) {
            if (StrUtil.isBlank(req.getUsername())) {
                throw new BusinessException("请输入账号");
            }
            SysUser user = findByUsername(req.getUsername());
            if (user == null) {
                throw new BusinessException("账号不存在");
            }
            if (!matchesContact(user, channel, target)) {
                throw new BusinessException("手机号或邮箱与账号不匹配");
            }
        } else if ("BIND".equals(scene)) {
            // 绑定场景需已登录，且目标不能被其他账号占用
            Long userId = SecurityUtil.getCurrentUserId();
            SysUser bound = findByChannel(channel, target);
            if (bound != null && !bound.getId().equals(userId)) {
                throw new BusinessException("该" + ("SMS".equals(channel) ? "手机号" : "邮箱") + "已被其他账号绑定");
            }
        } else {
            throw new BusinessException("不支持的验证场景");
        }
        return authCodeService.send(scene, channel, target);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(PasswordForgotReq req) {
        String channel = normalizeChannel(req.getChannel());
        String target = StrUtil.trim(req.getTarget());
        validateTarget(channel, target);

        SysUser user = findByUsername(req.getUsername());
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!matchesContact(user, channel, target)) {
            throw new BusinessException("手机号或邮箱与账号不匹配");
        }
        // 必须验证码校验通过后才允许设置新密码
        authCodeService.verify("RESET", channel, target, req.getCode());

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterReq req) {
        String username = StrUtil.trim(req.getUsername());
        String roleKey = StrUtil.trim(req.getRoleKey()).toUpperCase();
        if (!"TEACHER".equals(roleKey) && !"STUDENT".equals(roleKey)) {
            throw new BusinessException("仅支持注册教师或学生账号");
        }
        if (sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)) > 0) {
            throw new BusinessException("账号已存在");
        }

        String phone = StrUtil.trimToNull(req.getPhone());
        String email = StrUtil.trimToNull(req.getEmail());
        if (phone != null && sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, phone)) > 0) {
            throw new BusinessException("该手机号已被其他账号绑定");
        }
        if (email != null && sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email)) > 0) {
            throw new BusinessException("该邮箱已被其他账号绑定");
        }

        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey)
                .last("LIMIT 1"));
        if (role == null) {
            throw new BusinessException("角色不存在，请联系管理员");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(StrUtil.trim(req.getRealName()));
        user.setPhone(phone);
        user.setEmail(email);
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        sysUserRoleMapper.insert(userRole);
    }

    @Override
    public UserVO getCurrentUser() {
        return toUserVO(SecurityUtil.getLoginUser());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordReq req) {
        SysUser user = sysUserMapper.selectById(SecurityUtil.getCurrentUserId());
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO bindContact(BindContactReq req) {
        String channel = normalizeChannel(req.getChannel());
        String target = StrUtil.trim(req.getTarget());
        validateTarget(channel, target);

        Long userId = SecurityUtil.getCurrentUserId();
        SysUser other = findByChannel(channel, target);
        if (other != null && !other.getId().equals(userId)) {
            throw new BusinessException("该" + ("SMS".equals(channel) ? "手机号" : "邮箱") + "已被其他账号绑定");
        }
        // 验证码校验通过后才允许绑定
        authCodeService.verify("BIND", channel, target, req.getCode());

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if ("SMS".equals(channel)) {
            user.setPhone(target);
        } else {
            user.setEmail(target);
        }
        sysUserMapper.updateById(user);

        // 同步安全上下文中的用户信息，保证返回最新资料
        LoginUser loginUser = SecurityUtil.getLoginUser();
        loginUser.getUser().setPhone(user.getPhone());
        loginUser.getUser().setEmail(user.getEmail());
        return toUserVO(loginUser);
    }

    /**
     * 按账号、手机号、邮箱依次查找用户。
     */
    private SysUser findByAccount(String account) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, account)
                .last("LIMIT 1"));
        if (user != null) {
            return user;
        }
        user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, account)
                .last("LIMIT 1"));
        if (user != null) {
            return user;
        }
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, account)
                .last("LIMIT 1"));
    }

    private SysUser findByUsername(String username) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, StrUtil.trim(username))
                .last("LIMIT 1"));
    }

    private SysUser findByChannel(String channel, String target) {
        String column = "SMS".equals(channel) ? "phone" : "email";
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .apply(column + " = {0}", target)
                .last("LIMIT 1"));
    }

    private boolean matchesContact(SysUser user, String channel, String target) {
        if ("SMS".equals(channel)) {
            return StrUtil.isNotBlank(user.getPhone()) && user.getPhone().equals(target);
        }
        return StrUtil.isNotBlank(user.getEmail()) && user.getEmail().equalsIgnoreCase(target);
    }

    private String normalizeChannel(String channel) {
        String value = StrUtil.trim(channel).toUpperCase();
        if (!"SMS".equals(value) && !"EMAIL".equals(value)) {
            throw new BusinessException("不支持的验证方式");
        }
        return value;
    }

    private void validateTarget(String channel, String target) {
        if (StrUtil.isBlank(target)) {
            throw new BusinessException("请输入手机号或邮箱");
        }
        if ("SMS".equals(channel) && !target.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException("手机号格式不正确");
        }
        if ("EMAIL".equals(channel) && !target.matches("^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$")) {
            throw new BusinessException("邮箱格式不正确");
        }
    }

    private void assertEnabled(SysUser user) {
        if (Integer.valueOf(0).equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
    }

    /**
     * 验证码登录成功后签发 JWT。
     */
    private LoginResp buildLoginResp(SysUser user) {
        List<String> roles = sysRoleMapper.selectRoleKeysByUserId(user.getId());
        List<String> permissions = sysPermissionMapper.selectPermKeysByUserId(user.getId());
        LoginUser loginUser = new LoginUser(user, roles, permissions);

        String token = jwtUtil.generateToken(loginUser.getUsername(), user.getId(), roles, permissions);
        LoginResp resp = new LoginResp();
        resp.setToken(token);
        resp.setUser(toUserVO(loginUser));
        return resp;
    }

    /**
     * LoginUser -> UserVO，entity 不直接返回前端。
     */
    private UserVO toUserVO(LoginUser loginUser) {
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(loginUser.getUser(), vo);
        vo.setRoles(loginUser.getRoles());
        vo.setPermissions(loginUser.getPermissions());
        return vo;
    }
}
