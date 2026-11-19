package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.DiscussionCreateReq;
import com.exam.dto.req.DiscussionReplyReq;
import com.exam.service.DiscussionService;
import com.exam.util.Result;
import com.exam.vo.DiscussionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 答疑讨论接口（所有登录用户）。
 *
 * @author exam
 */
@Tag(name = "答疑讨论")
@RestController
@RequestMapping("/discussion")
@RequiredArgsConstructor
public class DiscussionController {

    private final DiscussionService discussionService;

    @Operation(summary = "分页查询答疑主题")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/page")
    public Result<Page<DiscussionVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false) Long courseId) {
        return Result.success(discussionService.pageDiscussions(keyword, status, courseId, pageNum, pageSize));
    }

    @Operation(summary = "答疑主题详情")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public Result<DiscussionVO> detail(@PathVariable Long id) {
        return Result.success(discussionService.getDiscussionDetail(id));
    }

    @Operation(summary = "发起答疑")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/create")
    public Result<DiscussionVO> create(@Validated @RequestBody DiscussionCreateReq req) {
        return Result.success(discussionService.createDiscussion(req));
    }

    @Operation(summary = "回复答疑")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/reply")
    public Result<Void> reply(@PathVariable Long id, @Validated @RequestBody DiscussionReplyReq req) {
        discussionService.replyDiscussion(id, req);
        return Result.success();
    }

    @Operation(summary = "标记答疑已解决")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/resolve")
    public Result<Void> resolve(@PathVariable Long id) {
        discussionService.resolveDiscussion(id);
        return Result.success();
    }

    @Operation(summary = "删除答疑")
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        discussionService.deleteDiscussion(id);
        return Result.success();
    }
}
