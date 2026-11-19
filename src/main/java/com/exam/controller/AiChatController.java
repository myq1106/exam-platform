package com.exam.controller;

import com.exam.ai.AiRecommendClient;
import com.exam.ai.dto.AiChatDto;
import com.exam.dto.LoginUser;
import com.exam.exception.BusinessException;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 全局 AI 助手对话接口。
 *
 * @author exam
 */
@Tag(name = "AI 助手")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiChatController {

    private static final int MAX_MESSAGES = 12;
    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final Set<String> ALLOWED_MESSAGE_ROLES = Set.of("user", "assistant");

    private final AiRecommendClient aiRecommendClient;

    /** 三角色多轮对话，角色信息由服务端根据登录态注入。 */
    @Operation(summary = "AI 助手多轮对话")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT')")
    @PostMapping("/chat")
    public Result<AiChatDto.Response> chat(@RequestBody AiChatDto.Request request) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        List<AiChatDto.Message> messages = sanitize(request == null ? null : request.messages());
        String role = resolveRole(loginUser.getRoles());
        String realName = loginUser.getUser().getRealName();
        String userName = realName == null || realName.isBlank() ? loginUser.getUsername() : realName;

        AiChatDto.Request aiRequest = new AiChatDto.Request(messages, role, userName);
        AiChatDto.Response response = aiRecommendClient.chat(aiRequest)
                .orElseThrow(() -> new BusinessException("AI 助手暂时不可用，请稍后重试"));
        return Result.success(response);
    }

    private List<AiChatDto.Message> sanitize(List<AiChatDto.Message> source) {
        if (source == null || source.isEmpty()) {
            throw new BusinessException(400, "请输入要咨询的问题");
        }
        int fromIndex = Math.max(0, source.size() - MAX_MESSAGES);
        List<AiChatDto.Message> messages = new ArrayList<>();
        for (AiChatDto.Message item : source.subList(fromIndex, source.size())) {
            if (item == null || !ALLOWED_MESSAGE_ROLES.contains(item.role())
                    || item.content() == null || item.content().isBlank()) {
                throw new BusinessException(400, "消息格式不正确");
            }
            String content = item.content().trim();
            if (content.length() > MAX_CONTENT_LENGTH) {
                throw new BusinessException(400, "单条消息不能超过 2000 字");
            }
            messages.add(new AiChatDto.Message(item.role(), content));
        }
        if (!"user".equals(messages.get(messages.size() - 1).role())) {
            throw new BusinessException(400, "最后一条消息必须是用户提问");
        }
        return messages;
    }

    private String resolveRole(List<String> roles) {
        if (roles != null && roles.contains("ADMIN")) {
            return "ADMIN";
        }
        if (roles != null && roles.contains("TEACHER")) {
            return "TEACHER";
        }
        return "STUDENT";
    }
}
