package com.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.dto.req.AchievementSaveReq;
import com.exam.entity.PointsLog;
import com.exam.service.GrowthService;
import com.exam.util.Result;
import com.exam.vo.AchievementVO;
import com.exam.vo.PointsAccountVO;
import com.exam.vo.RankItemVO;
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

import java.util.List;

/**
 * 学习成长接口：签到 / 积分 / 成就 / 排行榜。
 *
 * @author exam
 */
@Tag(name = "学习成长")
@RestController
@RequestMapping("/growth")
@RequiredArgsConstructor
public class GrowthController {

    private final GrowthService growthService;

    @Operation(summary = "每日签到")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/check-in")
    public Result<PointsAccountVO> checkIn() {
        return Result.success(growthService.checkIn());
    }

    @Operation(summary = "我的积分账户")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/my")
    public Result<PointsAccountVO> myAccount() {
        return Result.success(growthService.getMyAccount());
    }

    @Operation(summary = "积分流水分页")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/points-log")
    public Result<Page<PointsLog>> pointsLog(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(growthService.pageMyPointsLog(pageNum, pageSize));
    }

    @Operation(summary = "积分排行榜")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/leaderboard")
    public Result<List<RankItemVO>> leaderboard(@RequestParam(defaultValue = "total") String type) {
        return Result.success(growthService.leaderboard(type));
    }

    @Operation(summary = "成就列表")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/achievements")
    public Result<List<AchievementVO>> achievements() {
        return Result.success(growthService.listAchievements());
    }

    @Operation(summary = "新增 / 修改成就定义")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/achievement/save")
    public Result<Void> saveAchievement(@Validated @RequestBody AchievementSaveReq req) {
        growthService.saveAchievement(req);
        return Result.success();
    }

    @Operation(summary = "删除成就定义")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/achievement/{id}")
    public Result<Void> deleteAchievement(@PathVariable Long id) {
        growthService.deleteAchievement(id);
        return Result.success();
    }
}
