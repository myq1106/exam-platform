package com.exam.service;

import com.exam.entity.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 消息实时推送服务：按用户维护 SSE 连接，通知落库后即时推送到浏览器。
 *
 * @author exam
 */
@Slf4j
@Service
public class NotificationStreamService {

    /** 用户 id -> 该用户当前所有 SSE 连接（同一账号可多标签页在线） */
    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    /**
     * 建立 SSE 订阅。
     */
    public SseEmitter subscribe(Long userId) {
        // 0 表示不超时，由客户端断开或服务端心跳异常时清理
        SseEmitter emitter = new SseEmitter(0L);
        emitters.computeIfAbsent(userId, key -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(userId, emitter));
        emitter.onTimeout(() -> remove(userId, emitter));
        emitter.onError(error -> remove(userId, emitter));
        send(userId, emitter, SseEmitter.event().name("connected").data("ok"));
        return emitter;
    }

    /**
     * 推送一条通知给指定用户的全部在线连接。
     */
    public void push(Notification notification) {
        if (notification == null || notification.getUserId() == null) {
            return;
        }
        List<SseEmitter> list = emitters.get(notification.getUserId());
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", notification.getId());
        payload.put("title", notification.getTitle());
        payload.put("content", notification.getContent());
        payload.put("type", notification.getType());
        payload.put("bizId", notification.getBizId());
        payload.put("createTime", notification.getCreateTime());
        for (SseEmitter emitter : list) {
            send(notification.getUserId(), emitter, SseEmitter.event().name("notification").data(payload));
        }
    }

    /**
     * 心跳：每 25 秒发送一次注释帧，避免代理 / 网关因空闲断开连接。
     */
    @Scheduled(fixedDelay = 25000)
    public void heartbeat() {
        if (emitters.isEmpty()) {
            return;
        }
        emitters.forEach((userId, list) -> {
            for (SseEmitter emitter : new ArrayList<>(list)) {
                send(userId, emitter, SseEmitter.event().comment("ping"));
            }
        });
    }

    /**
     * 线程安全地发送事件，失败即视为连接已断开并移除。
     */
    private void send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            synchronized (emitter) {
                emitter.send(event);
            }
        } catch (Exception e) {
            log.debug("SSE 推送失败，关闭连接，userId={}", userId);
            remove(userId, emitter);
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // 连接已断开，忽略
            }
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(userId);
        if (list == null) {
            return;
        }
        list.remove(emitter);
        if (list.isEmpty()) {
            emitters.remove(userId);
        }
    }
}
