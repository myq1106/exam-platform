package com.exam.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.exam.exception.BusinessException;
import com.exam.service.AuthCodeService;
import com.exam.vo.CodeSendVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 手机/邮箱验证码实现。
 *
 * <p>邮箱验证码通过 SMTP 真实发送（需在 application.properties 配置 spring.mail.*）；
 * 短信网关尚未接入，仍以开发模式返回验证码。</p>
 *
 * @author exam
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthCodeServiceImpl implements AuthCodeService {

    /** 验证码有效期：5 分钟 */
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;

    /** 同一目标发送间隔：60 秒 */
    private static final long RESEND_MILLIS = 60 * 1000L;

    private final Map<String, CodeEntry> store = new ConcurrentHashMap<>();

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    /** 开发模式：通道未配置时验证码随响应返回，便于演示 */
    @Value("${exam.auth.code-debug:true}")
    private boolean debug;

    /** 发件人地址 */
    @Value("${exam.mail.from:}")
    private String mailFrom;

    /** SMTP 登录账号，用于判断邮件通道是否已配置 */
    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Override
    public CodeSendVO send(String scene, String channel, String target) {
        clearExpired();
        long now = System.currentTimeMillis();
        String key = key(scene, channel, target);

        CodeEntry old = store.get(key);
        if (old != null && now - old.sentAt() < RESEND_MILLIS) {
            long wait = (RESEND_MILLIS - (now - old.sentAt())) / 1000 + 1;
            throw new BusinessException("验证码发送过于频繁，请 " + wait + " 秒后重试");
        }

        String code = RandomUtil.randomNumbers(6);
        // 先投递，投递成功后再落库，避免发送失败仍可使用验证码
        boolean delivered = deliver(channel, target, code);
        if (!delivered && !debug) {
            throw new BusinessException("验证码发送失败：短信/邮件通道尚未配置");
        }
        store.put(key, new CodeEntry(code, now + EXPIRE_MILLIS, now));

        String masked = mask(channel, target);
        CodeSendVO vo = new CodeSendVO();
        vo.setMessage(("EMAIL".equals(channel) ? "验证码已发送至邮箱 " : "验证码已发送至手机 ") + masked);
        vo.setExpireSeconds(EXPIRE_MILLIS / 1000);
        if (!delivered) {
            vo.setDebugCode(code);
        }
        return vo;
    }

    @Override
    public void verify(String scene, String channel, String target, String code) {
        if (StrUtil.isBlank(code)) {
            throw new BusinessException("请输入验证码");
        }
        String key = key(scene, channel, target);
        CodeEntry entry = store.get(key);
        if (entry == null) {
            throw new BusinessException("请先获取验证码");
        }
        if (entry.expireAt() < System.currentTimeMillis()) {
            store.remove(key);
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!entry.code().equals(code.trim())) {
            throw new BusinessException("验证码错误");
        }
        store.remove(key);
    }

    /**
     * 验证码投递：邮箱走 SMTP 真实发送，短信暂为开发模式（仅记录日志）。
     *
     * @return true 表示已通过真实通道发送
     */
    private boolean deliver(String channel, String target, String code) {
        if (!"EMAIL".equals(channel)) {
            log.info("[验证码] 短信通道未接入，开发模式输出：target={}, code={}", mask(channel, target), code);
            return false;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || StrUtil.isBlank(mailUsername) || StrUtil.isBlank(mailFrom)) {
            log.info("[验证码] 邮件通道未配置，开发模式输出：target={}, code={}", mask(channel, target), code);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(target);
            message.setSubject("智学评测平台验证码");
            message.setText("你的验证码是：" + code + "，5 分钟内有效。若非本人操作请忽略本邮件。");
            mailSender.send(message);
            log.info("[验证码] 邮件已发送：target={}", mask(channel, target));
            return true;
        } catch (Exception e) {
            log.error("[验证码] 邮件发送失败：target={}", mask(channel, target), e);
            throw new BusinessException("验证码邮件发送失败，请稍后重试");
        }
    }

    private String key(String scene, String channel, String target) {
        return scene + ":" + channel + ":" + target;
    }

    private String mask(String channel, String target) {
        if ("EMAIL".equals(channel)) {
            int at = target.indexOf('@');
            if (at <= 1) {
                return target;
            }
            return target.substring(0, Math.min(2, at)) + "***" + target.substring(at);
        }
        return target.length() >= 7
                ? target.substring(0, 3) + "****" + target.substring(target.length() - 4)
                : target;
    }

    private void clearExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> e.getValue().expireAt() < now);
    }

    private record CodeEntry(String code, long expireAt, long sentAt) {
    }
}
