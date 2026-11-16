package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.exam.cache.StatisticsCache;
import com.exam.dto.LoginUser;
import com.exam.entity.ClassInfo;
import com.exam.entity.ClassStudent;
import com.exam.entity.ExamRecord;
import com.exam.entity.Paper;
import com.exam.entity.SysUser;
import com.exam.exception.BusinessException;
import com.exam.mapper.ClassStudentMapper;
import com.exam.mapper.ExamAnswerMapper;
import com.exam.service.ClassInfoService;
import com.exam.service.ExamRecordService;
import com.exam.service.PaperService;
import com.exam.service.StatisticsService;
import com.exam.service.SysUserService;
import com.exam.util.Result;
import com.exam.util.SecurityUtil;
import com.exam.vo.ClassStatisticsVO;
import com.exam.vo.KnowledgeMasteryVO;
import com.exam.vo.PaperRankingVO;
import com.exam.vo.PaperStatisticsVO;
import com.exam.vo.StudentReportVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学情统计 Service 实现。
 *
 * <p>统计口径：同一学生同一试卷多次作答时，仅统计其最新一次成绩，避免重考导致重复计数。</p>
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    /** 及格线：得分达到总分的 60% */
    private static final BigDecimal PASS_RATIO = new BigDecimal("0.6");

    private final PaperService paperService;
    private final ExamRecordService examRecordService;
    private final ClassStudentMapper classStudentMapper;
    private final ClassInfoService classInfoService;
    private final SysUserService sysUserService;
    private final ExamAnswerMapper examAnswerMapper;
    private final StatisticsCache statisticsCache;

    @Override
    public PaperStatisticsVO getPaperStatistics(Long paperId) {
        Paper paper = paperService.getById(paperId);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwner(paper);

        Optional<PaperStatisticsVO> cached = statisticsCache.get(paperId);
        if (cached.isPresent()) {
            return cached.get();
        }

        Long studentCount = classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, paper.getClassId()));
        List<ExamRecord> latest = latestAttempts(listRecordsByPaper(paperId));
        List<ExamRecord> graded = latest.stream()
                .filter(r -> Integer.valueOf(1).equals(r.getStatus()))
                .toList();

        PaperStatisticsVO vo = new PaperStatisticsVO();
        vo.setPaperId(paperId);
        vo.setPaperName(paper.getPaperName());
        vo.setTotalScore(paper.getTotalScore());
        vo.setStudentCount(studentCount);
        vo.setSubmittedCount((long) latest.size());
        vo.setGradedCount((long) graded.size());

        if (graded.isEmpty()) {
            vo.setAvgScore(BigDecimal.ZERO);
            vo.setMaxScore(BigDecimal.ZERO);
            vo.setMinScore(BigDecimal.ZERO);
            vo.setPassRate(BigDecimal.ZERO);
            vo.setScoreDistribution(emptyDistribution());
            statisticsCache.put(paperId, vo);
            return vo;
        }

        List<BigDecimal> scores = scores(graded);
        vo.setAvgScore(avg(scores));
        vo.setMaxScore(scores.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO));
        vo.setMinScore(scores.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO));
        vo.setPassRate(passRate(scores, paper.getTotalScore()));
        vo.setScoreDistribution(buildDistribution(graded, Map.of(paper.getId(), paper.getTotalScore())));
        statisticsCache.put(paperId, vo);
        return vo;
    }

    @Override
    public List<PaperRankingVO> getPaperRanking(Long paperId) {
        Paper paper = paperService.getById(paperId);
        if (paper == null) {
            throw new BusinessException("试卷不存在");
        }
        checkOwner(paper);

        List<ExamRecord> graded = latestAttempts(listRecordsByPaper(paperId)).stream()
                .filter(r -> Integer.valueOf(1).equals(r.getStatus()))
                .sorted(Comparator.comparing(ExamRecord::getTotalScore,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ExamRecord::getSubmitTime,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        Map<Long, SysUser> users = sysUserService.listByIds(
                        graded.stream().map(ExamRecord::getStudentId).distinct().toList())
                .stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        List<PaperRankingVO> result = new ArrayList<>(graded.size());
        for (int i = 0; i < graded.size(); i++) {
            ExamRecord record = graded.get(i);
            SysUser user = users.get(record.getStudentId());
            PaperRankingVO vo = new PaperRankingVO();
            vo.setRank(i + 1);
            vo.setStudentId(record.getStudentId());
            vo.setStudentName(user == null ? null : user.getRealName());
            vo.setStudentUsername(user == null ? null : user.getUsername());
            vo.setTotalScore(record.getTotalScore());
            vo.setObjectiveScore(record.getObjectiveScore());
            vo.setSubjectiveScore(record.getSubjectiveScore());
            vo.setStatus(record.getStatus());
            vo.setSubmitTime(record.getSubmitTime());
            result.add(vo);
        }
        return result;
    }

    @Override
    public ClassStatisticsVO getClassStatistics(Long classId) {
        ClassInfo classInfo = classInfoService.getById(classId);
        if (classInfo == null) {
            throw new BusinessException("班级不存在");
        }
        checkOwner(classInfo);

        List<Paper> papers = paperService.list(new LambdaQueryWrapper<Paper>()
                .eq(Paper::getClassId, classId)
                .orderByDesc(Paper::getCreateTime));
        Long studentCount = classStudentMapper.selectCount(new LambdaQueryWrapper<ClassStudent>()
                .eq(ClassStudent::getClassId, classId));

        ClassStatisticsVO vo = new ClassStatisticsVO();
        vo.setClassId(classId);
        vo.setClassName(classInfo.getClassName());
        vo.setStudentCount(studentCount);
        vo.setPaperCount((long) papers.size());

        List<Long> paperIds = papers.stream().map(Paper::getId).toList();
        Map<Long, BigDecimal> fullScores = papers.stream()
                .collect(Collectors.toMap(Paper::getId, p -> p.getTotalScore() == null ? BigDecimal.ZERO : p.getTotalScore(), (a, b) -> a));

        List<ExamRecord> latest = latestAttempts(listRecordsByPapers(paperIds));
        List<ExamRecord> graded = latest.stream()
                .filter(r -> Integer.valueOf(1).equals(r.getStatus()))
                .toList();

        if (graded.isEmpty()) {
            vo.setAvgScore(BigDecimal.ZERO);
            vo.setPassRate(BigDecimal.ZERO);
            vo.setScoreDistribution(emptyDistribution());
        } else {
            List<BigDecimal> scores = scores(graded);
            vo.setAvgScore(avg(scores));
            vo.setPassRate(passRate(scores, fullScores, graded));
            vo.setScoreDistribution(buildDistribution(graded, fullScores));
        }

        vo.setPapers(papers.stream().map(p -> getPaperStatistics(p.getId())).toList());
        return vo;
    }

    @Override
    public StudentReportVO getStudentReport(Long studentId) {
        SysUser student = sysUserService.getById(studentId);
        if (student == null) {
            throw new BusinessException("学生不存在");
        }
        checkStudentReportPermission(studentId);

        List<ExamRecord> records = examRecordService.list(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStudentId, studentId));
        List<ExamRecord> latest = latestAttempts(records);
        List<ExamRecord> graded = latest.stream()
                .filter(r -> Integer.valueOf(1).equals(r.getStatus()))
                .toList();

        List<Long> paperIds = latest.stream().map(ExamRecord::getPaperId).distinct().toList();
        Map<Long, BigDecimal> fullScores = paperService.listByIds(paperIds).stream()
                .collect(Collectors.toMap(Paper::getId, p -> p.getTotalScore() == null ? BigDecimal.ZERO : p.getTotalScore(), (a, b) -> a));

        StudentReportVO vo = new StudentReportVO();
        vo.setStudentId(studentId);
        vo.setStudentName(student.getRealName());
        vo.setStudentUsername(student.getUsername());
        vo.setAttemptCount((long) records.size());
        vo.setPaperCount((long) latest.size());

        if (graded.isEmpty()) {
            vo.setAvgScore(BigDecimal.ZERO);
            vo.setPassRate(BigDecimal.ZERO);
        } else {
            List<BigDecimal> scores = scores(graded);
            vo.setAvgScore(avg(scores));
            vo.setPassRate(passRate(scores, fullScores, graded));
        }

        List<KnowledgeMasteryVO> mastery = examAnswerMapper.selectKnowledgeMasteryByStudentId(studentId);
        mastery.forEach(m -> m.setMasteryRate(rate(m.getCorrectCount(), m.getTotalCount())));
        vo.setKnowledgeMastery(mastery);
        return vo;
    }

    /**
     * 校验当前登录用户是否可查看试卷统计：试卷创建者或管理员。
     */
    private void checkOwner(Paper paper) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = isAdmin(loginUser);
        if (!loginUser.getUserId().equals(paper.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看自己试卷的统计信息");
        }
    }

    /**
     * 校验当前登录用户是否可查看班级统计：班级任课教师或管理员。
     */
    private void checkOwner(ClassInfo classInfo) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isAdmin = isAdmin(loginUser);
        if (!loginUser.getUserId().equals(classInfo.getTeacherId()) && !isAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "只能查看自己班级的统计信息");
        }
    }

    /**
     * 学生报告权限：本人、教师或管理员可查看。
     */
    private void checkStudentReportPermission(Long studentId) {
        LoginUser loginUser = SecurityUtil.getLoginUser();
        boolean isTeacherOrAdmin = isTeacher(loginUser) || isAdmin(loginUser);
        if (!loginUser.getUserId().equals(studentId) && !isTeacherOrAdmin) {
            throw new BusinessException(Result.CODE_FORBIDDEN, "无权查看该学生的学情报告");
        }
    }

    private boolean isAdmin(LoginUser loginUser) {
        return loginUser.getRoles() != null && loginUser.getRoles().contains("ADMIN");
    }

    private boolean isTeacher(LoginUser loginUser) {
        return loginUser.getRoles() != null && loginUser.getRoles().contains("TEACHER");
    }

    /**
     * 同一试卷同一学生仅保留最新一次作答（按交卷时间，其次按 id）。
     */
    private List<ExamRecord> latestAttempts(List<ExamRecord> records) {
        Map<String, ExamRecord> latest = new LinkedHashMap<>();
        for (ExamRecord record : records) {
            String key = record.getPaperId() + ":" + record.getStudentId();
            ExamRecord current = latest.get(key);
            if (current == null || isNewer(record, current)) {
                latest.put(key, record);
            }
        }
        return new ArrayList<>(latest.values());
    }

    private boolean isNewer(ExamRecord candidate, ExamRecord current) {
        LocalDateTime ct = candidate.getSubmitTime();
        LocalDateTime cur = current.getSubmitTime();
        if (ct == null && cur == null) {
            return candidate.getId() != null && current.getId() != null && candidate.getId() > current.getId();
        }
        if (ct == null) {
            return false;
        }
        if (cur == null) {
            return true;
        }
        if (ct.isEqual(cur)) {
            return candidate.getId() != null && current.getId() != null && candidate.getId() > current.getId();
        }
        return ct.isAfter(cur);
    }

    private List<ExamRecord> listRecordsByPaper(Long paperId) {
        return examRecordService.list(new LambdaQueryWrapper<ExamRecord>().eq(ExamRecord::getPaperId, paperId));
    }

    private List<ExamRecord> listRecordsByPapers(List<Long> paperIds) {
        if (paperIds == null || paperIds.isEmpty()) {
            return List.of();
        }
        return examRecordService.list(new LambdaQueryWrapper<ExamRecord>().in(ExamRecord::getPaperId, paperIds));
    }

    private List<BigDecimal> scores(List<ExamRecord> records) {
        return records.stream().map(ExamRecord::getTotalScore).filter(Objects::nonNull).toList();
    }

    private BigDecimal avg(List<BigDecimal> scores) {
        if (scores.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal passRate(List<BigDecimal> scores, BigDecimal fullScore) {
        if (scores.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long passCount = scores.stream().filter(s -> isPass(s, fullScore)).count();
        return BigDecimal.valueOf(passCount).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * 多试卷场景下按各自满分计算及格率。
     */
    private BigDecimal passRate(List<BigDecimal> scores, Map<Long, BigDecimal> fullScores, List<ExamRecord> graded) {
        if (graded.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long passCount = 0;
        for (ExamRecord record : graded) {
            if (isPass(record.getTotalScore(), fullScores.get(record.getPaperId()))) {
                passCount++;
            }
        }
        return BigDecimal.valueOf(passCount).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(graded.size()), 2, RoundingMode.HALF_UP);
    }

    private boolean isPass(BigDecimal score, BigDecimal fullScore) {
        if (score == null) {
            return false;
        }
        if (fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0) {
            return true;
        }
        return score.compareTo(fullScore.multiply(PASS_RATIO)) >= 0;
    }

    private LinkedHashMap<String, Integer> emptyDistribution() {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        map.put("0-59", 0);
        map.put("60-69", 0);
        map.put("70-79", 0);
        map.put("80-89", 0);
        map.put("90-100", 0);
        return map;
    }

    private LinkedHashMap<String, Integer> buildDistribution(List<ExamRecord> graded, Map<Long, BigDecimal> fullScores) {
        LinkedHashMap<String, Integer> map = emptyDistribution();
        for (ExamRecord record : graded) {
            String bucket = bucketOf(percent(record.getTotalScore(), fullScores.get(record.getPaperId())));
            map.merge(bucket, 1, Integer::sum);
        }
        return map;
    }

    private int percent(BigDecimal score, BigDecimal fullScore) {
        if (score == null) {
            return 0;
        }
        if (fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return score.multiply(BigDecimal.valueOf(100)).divide(fullScore, 0, RoundingMode.DOWN).intValue();
    }

    private String bucketOf(int percent) {
        if (percent < 60) {
            return "0-59";
        } else if (percent < 70) {
            return "60-69";
        } else if (percent < 80) {
            return "70-79";
        } else if (percent < 90) {
            return "80-89";
        }
        return "90-100";
    }

    private BigDecimal rate(Integer correctCount, Integer totalCount) {
        if (correctCount == null || totalCount == null || totalCount == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(correctCount).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalCount), 1, RoundingMode.HALF_UP);
    }
}
