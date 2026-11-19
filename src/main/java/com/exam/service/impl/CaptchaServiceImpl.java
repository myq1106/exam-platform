package com.exam.service.impl;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.exam.exception.BusinessException;
import com.exam.service.CaptchaService;
import com.exam.vo.CaptchaVO;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图形验证码实现：内存存储，有效期 2 分钟，校验后立即失效。
 *
 * @author exam
 */
@Service
public class CaptchaServiceImpl implements CaptchaService {

    /** 验证码有效期：2 分钟 */
    private static final long TTL_MILLIS = 2 * 60 * 1000L;

    /** 验证码长度 */
    private static final int CODE_LENGTH = 4;

    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();

    @Override
    public CaptchaVO generate() {
        clearExpired();
        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(120, 40, CODE_LENGTH, 60);
        String captchaId = IdUtil.fastSimpleUUID();
        store.put(captchaId, new CaptchaEntry(captcha.getCode(), System.currentTimeMillis() + TTL_MILLIS));

        CaptchaVO vo = new CaptchaVO();
        vo.setCaptchaId(captchaId);
        vo.setImage(captcha.getImageBase64Data());
        return vo;
    }

    @Override
    public void verify(String captchaId, String code) {
        if (StrUtil.isBlank(captchaId) || StrUtil.isBlank(code)) {
            throw new BusinessException("请输入图形验证码");
        }
        CaptchaEntry entry = store.remove(captchaId);
        if (entry == null || entry.expireAt() < System.currentTimeMillis()) {
            throw new BusinessException("验证码已过期，请点击图片刷新");
        }
        if (!entry.code().equalsIgnoreCase(code.trim())) {
            throw new BusinessException("图形验证码错误");
        }
    }

    private void clearExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> e.getValue().expireAt() < now);
    }

    private record CaptchaEntry(String code, long expireAt) {
    }
}
