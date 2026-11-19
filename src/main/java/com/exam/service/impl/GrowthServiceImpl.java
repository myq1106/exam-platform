package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.RankRow;
import com.exam.dto.req.AchievementSaveReq;
import com.exam.entity.Achievement;
import com.exam.entity.ExamRecord;
import com.exam.entity.LearningProgress;
import com.exam.entity.PointsAccount;
import com.exam.entity.PointsLog;
import com.exam.entity.SysUser;
import com.exam.entity.UserAchievement;
import com.exam.exception.BusinessException;
import com.exam.mapper.AchievementMapper;
import com.exam.mapper.ExamRecordMapper;
import com.exam.mapper.LearningProgressMapper;
import com.exam.mapper.PointsAccountMapper;
import com.exam.mapper.PointsLogMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.mapper.UserAchievementMapper;
import com.exam.service.GrowthService;
import com.exam.util.SecurityUtil;
import com.exam.vo.AchievementVO;
import com.exam.vo.PointsAccountVO;
import com.exam.vo.RankItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 学习成长 Service 实现。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class GrowthServiceImpl extends ServiceImpl<PointsAccountMapper, PointsAccount> implements GrowthService {

    /** 成长等级名称（从低到高）。 */
    private static final String[] LEVEL_NAMES = {"青铜", "白银", "黄金", "铂金", "钻石", "王者"};
    /** 成长等级积分门槛（从低到高）。 */
    private static final int[] LEVEL_THRESHOLDS = {0, 100, 300, 600, 1000, 2000};

    private final PointsAccountMapper pointsAccountMapper;
    private final PointsLogMapper pointsLogMapper;
    private final AchievementMapper achievementMapper;
    private final UserAchievementMapper userAchievementMapper;
    private final ExamRecordMapper examRecordMapper;
    private final LearningProgressMapper learningProgressMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PointsAccountVO checkIn() {
        Long userId = SecurityUtil.getCurrentUserId();
        PointsAccount account = getOrCreateAccount(userId);
        LocalDate today = LocalDate.now();
        if (account.getLastCheckInDate() != null && account.getLastCheckInDate().equals(today)) {
            throw new BusinessException("今天已签到，明天再来吧");
        }
        LocalDate yesterday = today.minusDays(1);
        int newStreak = (account.getLastCheckInDate() != null && account.getLastCheckInDate().equals(yesterday))
                ? account.getStreakDays() + 1 : 1;
        account.setStreakDays(newStreak);
        account.setMaxStreakDays(Math.max(account.getMaxStreakDays(), newStreak));
        account.setTotalCheckInDays(account.getTotalCheckInDays() + 1);
        account.setLastCheckInDate(today);
        int gain = 5 + Math.min(newStreak, 30);
        account.setPoints(account.getPoints() + gain);
        pointsAccountMapper.updateById(account);
        insertLog(userId, 1, gain, "每日签到，连续 " + newStreak + " 天", null);
        evaluateAchievementsInternal(userId);
        return toAccountVO(account);
    }

    @Override
    public PointsAccountVO getMyAccount() {
        PointsAccount account = getOrCreateAccount(SecurityUtil.getCurrentUserId());
        return toAccountVO(account);
    }

    @Override
    public Page<PointsLog> pageMyPointsLog(long pageNum, long pageSize) {
        Long userId = SecurityUtil.getCurrentUserId();
        return pointsLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<PointsLog>()
                        .eq(PointsLog::getUserId, userId)
                        .orderByDesc(PointsLog::getCreateTime));
    }

    @Override
    public List<RankItemVO> leaderboard(String type) {
        int limit = 50;
        if ("weekly".equals(type) || "monthly".equals(type)) {
            LocalDate today = LocalDate.now();
            LocalDateTime start;
            if ("weekly".equals(type)) {
                start = today.with(DayOfWeek.MONDAY).atStartOfDay();
            } else {
                start = today.withDayOfMonth(1).atStartOfDay();
            }
            List<RankRow> rows = pointsLogMapper.rankByPoints(start, LocalDateTime.now().plusSeconds(1), limit);
            LinkedHashMap<Long, Integer> pointsMap = new LinkedHashMap<>();
            rows.forEach(r -> pointsMap.put(r.getUserId(), r.getPoints()));
            return toRankItems(pointsMap);
        }
        // total：按账户累计积分
        List<PointsAccount> accounts = pointsAccountMapper.selectList(new LambdaQueryWrapper<PointsAccount>()
                .orderByDesc(PointsAccount::getPoints)
                .last("LIMIT " + limit));
        LinkedHashMap<Long, Integer> pointsMap = new LinkedHashMap<>();
        accounts.forEach(a -> pointsMap.put(a.getUserId(), a.getPoints()));
        return toRankItems(pointsMap);
    }

    @Override
    public List<AchievementVO> listAchievements() {
        Long userId = SecurityUtil.getCurrentUserId();
        List<Achievement> all = achievementMapper.selectList(new LambdaQueryWrapper<Achievement>()
                .orderByAsc(Achievement::getConditionType)
                .orderByAsc(Achievement::getConditionValue));
        Map<Long, LocalDateTime> unlockedTime = userAchievementMapper.selectList(new LambdaQueryWrapper<UserAchievement>()
                        .eq(UserAchievement::getUserId, userId))
                .stream().collect(Collectors.toMap(UserAchievement::getAchievementId, UserAchievement::getUnlockedTime));
        return all.stream().map(a -> toAchievementVO(a, unlockedTime.get(a.getId()))).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAchievement(AchievementSaveReq req) {
        if (req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException("成就编码不能为空");
        }
        if (req.getName() == null || req.getName().isBlank()) {
            throw new BusinessException("成就名称不能为空");
        }
        Achievement achievement;
        if (req.getId() == null) {
            achievement = new Achievement();
        } else {
            achievement = achievementMapper.selectById(req.getId());
            if (achievement == null) {
                throw new BusinessException("成就不存在");
            }
        }
        Long duplicate = achievementMapper.selectCount(new LambdaQueryWrapper<Achievement>()
                .eq(Achievement::getCode, req.getCode())
                .ne(req.getId() != null, Achievement::getId, req.getId()));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException("成就编码已存在");
        }
        achievement.setCode(req.getCode());
        achievement.setName(req.getName());
        achievement.setDescription(req.getDescription());
        achievement.setIcon(req.getIcon());
        achievement.setConditionType(req.getConditionType());
        achievement.setConditionValue(req.getConditionValue());
        achievement.setRewardPoints(req.getRewardPoints() == null ? 0 : req.getRewardPoints());
        if (achievement.getId() == null) {
            achievementMapper.insert(achievement);
        } else {
            achievementMapper.updateById(achievement);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAchievement(Long id) {
        achievementMapper.deleteById(id);
        userAchievementMapper.delete(new LambdaQueryWrapper<UserAchievement>()
                .eq(UserAchievement::getAchievementId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void awardPoints(Long userId, int type, int points, String description, Long bizId) {
        if (userId == null || points == 0) {
            return;
        }
        PointsAccount account = getOrCreateAccount(userId);
        account.setPoints(account.getPoints() + points);
        pointsAccountMapper.updateById(account);
        insertLog(userId, type, points, description, bizId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void evaluateAchievements(Long userId) {
        if (userId == null) {
            return;
        }
        evaluateAchievementsInternal(userId);
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private void evaluateAchievementsInternal(Long userId) {
        List<Achievement> all = achievementMapper.selectList(null);
        if (all.isEmpty()) {
            return;
        }
        Set<Long> unlockedIds = userAchievementMapper.selectList(new LambdaQueryWrapper<UserAchievement>()
                        .eq(UserAchievement::getUserId, userId))
                .stream().map(UserAchievement::getAchievementId).collect(Collectors.toSet());
        PointsAccount account = getOrCreateAccount(userId);

        // 统计指标
        int checkinTotal = account.getTotalCheckInDays();
        int streak = account.getStreakDays();
        int points = account.getPoints();
        long examCount = examRecordMapper.selectCount(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, userId));
        BigDecimal bestScore = bestExamScore(userId);
        long learnedLessons = learningProgressMapper.selectCount(new LambdaQueryWrapper<LearningProgress>()
                .eq(LearningProgress::getUserId, userId)
                .eq(LearningProgress::getStatus, 2));

        int bonusTotal = 0;
        for (Achievement a : all) {
            if (unlockedIds.contains(a.getId())) {
                continue;
            }
            if (met(a, checkinTotal, streak, examCount, bestScore, points, learnedLessons)) {
                UserAchievement ua = new UserAchievement();
                ua.setUserId(userId);
                ua.setAchievementId(a.getId());
                ua.setUnlockedTime(LocalDateTime.now());
                userAchievementMapper.insert(ua);
                int reward = a.getRewardPoints() == null ? 0 : a.getRewardPoints();
                if (reward > 0) {
                    bonusTotal += reward;
                    insertLog(userId, 5, reward, "解锁成就「" + a.getName() + "」", a.getId());
                }
            }
        }
        if (bonusTotal > 0) {
            account.setPoints(account.getPoints() + bonusTotal);
            pointsAccountMapper.updateById(account);
        }
    }

    private boolean met(Achievement a, int checkinTotal, int streak, long examCount,
                        BigDecimal bestScore, int points, long learnedLessons) {
        int value = a.getConditionValue() == null ? 0 : a.getConditionValue();
        return switch (a.getConditionType() == null ? 0 : a.getConditionType()) {
            case 1 -> checkinTotal >= value;
            case 2 -> streak >= value;
            case 3 -> examCount >= value;
            case 4 -> bestScore != null && bestScore.compareTo(BigDecimal.valueOf(value)) >= 0;
            case 5 -> points >= value;
            case 6 -> learnedLessons >= value;
            default -> false;
        };
    }

    private BigDecimal bestExamScore(Long userId) {
        List<ExamRecord> records = examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, userId)
                .eq(ExamRecord::getStatus, 1)
                .orderByDesc(ExamRecord::getTotalScore)
                .last("LIMIT 1"));
        return records.isEmpty() ? null : records.get(0).getTotalScore();
    }

    private PointsAccount getOrCreateAccount(Long userId) {
        PointsAccount account = pointsAccountMapper.selectOne(new LambdaQueryWrapper<PointsAccount>()
                .eq(PointsAccount::getUserId, userId));
        if (account == null) {
            account = new PointsAccount();
            account.setUserId(userId);
            account.setPoints(0);
            account.setStreakDays(0);
            account.setMaxStreakDays(0);
            account.setTotalCheckInDays(0);
            pointsAccountMapper.insert(account);
        }
        return account;
    }

    private void insertLog(Long userId, int type, int points, String description, Long bizId) {
        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setType(type);
        log.setPoints(points);
        log.setDescription(description);
        log.setBizId(bizId);
        pointsLogMapper.insert(log);
    }

    private PointsAccountVO toAccountVO(PointsAccount account) {
        PointsAccountVO vo = new PointsAccountVO();
        vo.setUserId(account.getUserId());
        vo.setPoints(account.getPoints());
        vo.setStreakDays(account.getStreakDays());
        vo.setMaxStreakDays(account.getMaxStreakDays());
        vo.setTotalCheckInDays(account.getTotalCheckInDays());
        vo.setTodayCheckedIn(account.getLastCheckInDate() != null
                && account.getLastCheckInDate().equals(LocalDate.now()));
        int level = levelOf(account.getPoints());
        vo.setLevel(level);
        vo.setLevelName(LEVEL_NAMES[level - 1]);
        if (level < LEVEL_THRESHOLDS.length) {
            int next = LEVEL_THRESHOLDS[level];
            int cur = LEVEL_THRESHOLDS[level - 1];
            vo.setNextLevelPoints(next);
            vo.setLevelProgress(Math.max(0, Math.min(100,
                    (int) Math.round((account.getPoints() - cur) * 100.0 / (next - cur)))));
        } else {
            vo.setNextLevelPoints(null);
            vo.setLevelProgress(100);
        }
        return vo;
    }

    private AchievementVO toAchievementVO(Achievement a, LocalDateTime unlockedTime) {
        AchievementVO vo = new AchievementVO();
        vo.setId(a.getId());
        vo.setCode(a.getCode());
        vo.setName(a.getName());
        vo.setDescription(a.getDescription());
        vo.setIcon(a.getIcon());
        vo.setConditionType(a.getConditionType());
        vo.setConditionValue(a.getConditionValue());
        vo.setRewardPoints(a.getRewardPoints());
        vo.setUnlocked(unlockedTime != null);
        vo.setUnlockedTime(unlockedTime);
        return vo;
    }

    private List<RankItemVO> toRankItems(LinkedHashMap<Long, Integer> pointsMap) {
        if (pointsMap.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = new ArrayList<>(pointsMap.keySet());
        Map<Long, PointsAccount> accounts = pointsAccountMapper.selectList(new LambdaQueryWrapper<PointsAccount>()
                        .in(PointsAccount::getUserId, userIds))
                .stream().collect(Collectors.toMap(PointsAccount::getUserId, a -> a));
        Map<Long, SysUser> users = sysUserMapper.selectBatchIds(userIds)
                .stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        List<RankItemVO> list = new ArrayList<>();
        int rank = 1;
        for (Long uid : userIds) {
            int pts = pointsMap.get(uid);
            RankItemVO vo = new RankItemVO();
            vo.setRank(rank++);
            vo.setUserId(uid);
            SysUser user = users.get(uid);
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setRealName(user.getRealName());
            }
            vo.setPoints(pts);
            PointsAccount account = accounts.get(uid);
            vo.setStreakDays(account == null ? 0 : account.getStreakDays());
            int level = levelOf(pts);
            vo.setLevel(level);
            vo.setLevelName(LEVEL_NAMES[level - 1]);
            list.add(vo);
        }
        return list;
    }

    private int levelOf(int points) {
        int level = 1;
        for (int i = 0; i < LEVEL_THRESHOLDS.length; i++) {
            if (points >= LEVEL_THRESHOLDS[i]) {
                level = i + 1;
            }
        }
        return level;
    }
}
