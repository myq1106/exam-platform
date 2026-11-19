package com.exam.config;

import com.exam.dto.LoginUser;
import com.exam.entity.OperationLog;
import com.exam.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 操作日志拦截器：记录登录用户的写操作（POST / PUT / DELETE / PATCH）。
 *
 * @author exam
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OperationLogInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = "operation.startAt";
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    private final OperationLogService operationLogService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        String method = request.getMethod();
        if (!WRITE_METHODS.contains(method)) {
            return;
        }
        String path = request.getRequestURI();
        if (shouldSkip(path)) {
            return;
        }
        try {
            OperationLog operationLog = new OperationLog();
            operationLog.setMethod(method);
            operationLog.setPath(path);
            operationLog.setIp(clientIp(request));
            operationLog.setStatus(response.getStatus());

            Object startAt = request.getAttribute(START_ATTR);
            if (startAt instanceof Long start) {
                operationLog.setCostMs(System.currentTimeMillis() - start);
            }

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
                operationLog.setUserId(loginUser.getUserId());
                operationLog.setUsername(loginUser.getUsername());
            }

            if (handler instanceof HandlerMethod handlerMethod) {
                Operation operation = handlerMethod.getMethodAnnotation(Operation.class);
                if (operation != null && !operation.summary().isBlank()) {
                    operationLog.setAction(operation.summary());
                }
            }
            operationLogService.record(operationLog);
        } catch (Exception e) {
            log.warn("记录操作日志失败：{}", e.getMessage());
        }
    }

    private boolean shouldSkip(String path) {
        return path.startsWith("/doc") || path.startsWith("/webjars")
                || path.startsWith("/v3/api-docs") || path.startsWith("/swagger")
                || path.startsWith("/operation-log");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
