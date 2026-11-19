package com.exam.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.exam.exception.BusinessException;
import com.exam.service.AuthCodeService;
import com.exam.vo.CodeSendVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 手机/邮箱验证码实现。
 *
 * <p>当前项目未接入短信网关与 SMTP 服务器，验证码默认以“开发模式”返回给前端展示；
 * 接入真实通道后只需替换 {@link #deliver} 方法即可。</p>
 *
 * @author exam
 */
@Slf4j
@Service
public class AuthCodeServiceImpl implements AuthCodeService {

    /** 验证码有效期：5 分钟 */
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;

    /** 同一目标发送间隔：60 秒 */
    private static final long RESEND_MILLIS = 60 * 1000L;

    private final Map<String, CodeEntry> store = new ConcurrentHashMap<>();

    /** 开发模式：验证码随响应返回，便于没有短信/邮件通道时演示 */
    @Value("${exam.auth.code-debug:true}")
    private boolean debug;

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
        store.put(key, new CodeEntry(code, now + EXPIRE_MILLIS, now));

        String masked = mask(channel, target);
        deliver(channel, target, code);

        CodeSendVO vo = new CodeSendVO();
        vo.setMessage(("EMAIL".equals(channel) ? "验证码已发送至邮箱 " : "验证码已发送至手机 ") + masked);
        vo.setExpireSeconds(EXPIRE_MILLIS / 1000);
        if (debug) {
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
     * 验证码投递。当前为开发模式：仅记录日志，由前端提示验证码。
     * 接入短信网关 / SMTP 后在此实现真实发送。
     */
    private void deliver(String channel, String target, String code) {
        log.info("[验证码] channel={}, target={}, code={}", channel, mask(channel, target), debug ? code : "******");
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
