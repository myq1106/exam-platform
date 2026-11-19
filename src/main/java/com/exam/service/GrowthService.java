package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.AchievementSaveReq;
import com.exam.entity.PointsAccount;
import com.exam.entity.PointsLog;
import com.exam.vo.AchievementVO;
import com.exam.vo.PointsAccountVO;
import com.exam.vo.RankItemVO;

import java.util.List;

/**
 * 学习成长 Service：签到、积分、成就、排行榜。
 *
 * @author exam
 */
public interface GrowthService extends IService<PointsAccount> {

    /** 每日签到，返回最新账户。 */
    PointsAccountVO checkIn();

    /** 当前用户积分账户（含成长等级与今日签到状态）。 */
    PointsAccountVO getMyAccount();

    /** 当前用户积分流水分页。 */
    Page<PointsLog> pageMyPointsLog(long pageNum, long pageSize);

    /** 积分排行榜（total / weekly / monthly）。 */
    List<RankItemVO> leaderboard(String type);

    /** 成就列表（含当前用户解锁状态）。 */
    List<AchievementVO> listAchievements();

    /** 新增 / 修改成就定义（管理员）。 */
    void saveAchievement(AchievementSaveReq req);

    /** 删除成就定义（管理员）。 */
    void deleteAchievement(Long id);

    /** 为用户发放积分并记录流水（供考试 / 学习等业务事件调用）。 */
    void awardPoints(Long userId, int type, int points, String description, Long bizId);

    /** 评估并解锁用户新达成的成就。 */
    void evaluateAchievements(Long userId);
}
