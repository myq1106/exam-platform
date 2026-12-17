package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.AutoPaperReq;
import com.exam.dto.req.PaperCreateReq;
import com.exam.dto.req.PaperUpdateReq;
import com.exam.service.PaperService;
import com.exam.util.Result;
import com.exam.vo.PaperDetailVO;
import com.exam.vo.PaperVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 试卷管理接口。
 *
 * @author exam
 */
@Tag(name = "试卷管理")
@RestController
@RequestMapping("/paper")
@RequiredArgsConstructor
public class PaperController {

    private final PaperService paperService;

    /**
     * 教师创建试卷（组卷）。
     */
    @Operation(summary = "教师创建试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @PostMapping("/create")
    public Result<PaperVO> create(@Validated @RequestBody PaperCreateReq req) {
        return Result.success(paperService.createPaper(req));
    }

    /**
     * 教师智能组卷（按题型数量从已审核题库随机抽题）。
     */
    @Operation(summary = "教师智能组卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @PostMapping("/auto-generate")
    public Result<PaperVO> autoGenerate(@Validated @RequestBody AutoPaperReq req) {
        return Result.success(paperService.autoGeneratePaper(req));
    }

    /**
     * 教师发布试卷。
     */
    @Operation(summary = "教师发布试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        paperService.publishPaper(id);
        return Result.success();
    }

    /**
     * 教师删除未发布试卷。
     */
    @Operation(summary = "教师删除试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        paperService.deletePaper(id);
        return Result.success();
    }

    /**
     * 复制试卷（生成未发布副本）。
     */
    @Operation(summary = "复制试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @PostMapping("/{id}/copy")
    public Result<PaperVO> copy(@PathVariable Long id) {
        return Result.success(paperService.copyPaper(id));
    }

    /**
     * 修改考试安排（名称 / 开放时间 / 限时 / 重考次数）。
     */
    @Operation(summary = "修改考试安排")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @PutMapping("/update")
    public Result<PaperVO> update(@Validated @RequestBody PaperUpdateReq req) {
        return Result.success(paperService.updatePaper(req));
    }

    /**
     * 教师分页查询自己的试卷。
     */
    @Operation(summary = "教师分页查询自己的试卷")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('paper:manage')")
    @GetMapping("/page")
    public Result<Page<PaperVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                      @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(paperService.pageMyPapers(pageNum, pageSize));
    }

    /**
     * 学生查看本班已发布试卷列表。
     */
    @Operation(summary = "学生查看本班已发布试卷列表")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/student/list")
    public Result<List<PaperVO>> studentList() {
        return Result.success(paperService.listStudentPapers());
    }

    /**
     * 获取试卷详情（学生端参考答案脱敏）。
     */
    @Operation(summary = "获取试卷详情")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/detail")
    public Result<PaperDetailVO> detail(@PathVariable Long id) {
        return Result.success(paperService.getPaperDetail(id));
    }
}
