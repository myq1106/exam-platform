package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.req.StudyPlanSaveReq;
import com.exam.entity.StudyDurationLog;
import com.exam.entity.StudyPlan;
import com.exam.mapper.StudyDurationLogMapper;
import com.exam.mapper.StudyPlanMapper;
import com.exam.service.StudyPlanService;
import com.exam.util.SecurityUtil;
import com.exam.vo.StudyPlanVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 学生学习计划 Service 实现。实际学习时长取自 study_duration_log 按日汇总。
 *
 * @author exam
 */
@Service
@RequiredArgsConstructor
public class StudyPlanServiceImpl extends ServiceImpl<StudyPlanMapper, StudyPlan> implements StudyPlanService {

    private final StudyPlanMapper studyPlanMapper;
    private final StudyDurationLogMapper studyDurationLogMapper;

    @Override
    public StudyPlanVO today() {
        Long userId = SecurityUtil.getCurrentUserId();
        LocalDate today = LocalDate.now();
        StudyPlan plan = studyPlanMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .eq(StudyPlan::getPlanDate, today)
                .last("LIMIT 1"));
        return toVO(today, plan, studiedSecondsToday(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyPlanVO save(StudyPlanSaveReq req) {
        Long userId = SecurityUtil.getCurrentUserId();
        LocalDate today = LocalDate.now();
        StudyPlan plan = studyPlanMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .eq(StudyPlan::getPlanDate, today)
                .last("LIMIT 1"));
        if (plan == null) {
            plan = new StudyPlan();
            plan.setUserId(userId);
            plan.setPlanDate(today);
        }
        plan.setTargetMinutes(req.getTargetMinutes());
        plan.setRemark(req.getRemark());
        if (plan.getId() == null) {
            studyPlanMapper.insert(plan);
        } else {
            studyPlanMapper.updateById(plan);
        }
        return toVO(today, plan, studiedSecondsToday(userId));
    }

    @Override
    public List<StudyPlanVO> recent(int days) {
        Long userId = SecurityUtil.getCurrentUserId();
        int n = Math.max(1, Math.min(days, 30));
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(n - 1L);

        Map<LocalDate, StudyPlan> plans = studyPlanMapper.selectList(new LambdaQueryWrapper<StudyPlan>()
                        .eq(StudyPlan::getUserId, userId)
                        .ge(StudyPlan::getPlanDate, start)
                        .le(StudyPlan::getPlanDate, today))
                .stream().collect(Collectors.toMap(StudyPlan::getPlanDate, p -> p, (a, b) -> a));

        Map<LocalDate, Long> studied = studyDurationLogMapper.selectList(new LambdaQueryWrapper<StudyDurationLog>()
                        .eq(StudyDurationLog::getUserId, userId)
                        .ge(StudyDurationLog::getStudyDate, start))
                .stream().collect(Collectors.groupingBy(StudyDurationLog::getStudyDate,
                        Collectors.summingLong(l -> l.getDurationSeconds() == null ? 0 : l.getDurationSeconds())));

        List<StudyPlanVO> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            LocalDate date = start.plusDays(i);
            result.add(toVO(date, plans.get(date), studied.getOrDefault(date, 0L)));
        }
        return result;
    }

    private long studiedSecondsToday(Long userId) {
        return studyDurationLogMapper.selectList(new LambdaQueryWrapper<StudyDurationLog>()
                        .eq(StudyDurationLog::getUserId, userId)
                        .eq(StudyDurationLog::getStudyDate, LocalDate.now()))
                .stream().mapToLong(l -> l.getDurationSeconds() == null ? 0 : l.getDurationSeconds()).sum();
    }

    private StudyPlanVO toVO(LocalDate date, StudyPlan plan, long studiedSeconds) {
        StudyPlanVO vo = new StudyPlanVO();
        vo.setPlanDate(date);
        int target = plan == null || plan.getTargetMinutes() == null ? 0 : plan.getTargetMinutes();
        int studiedMinutes = (int) Math.round(studiedSeconds / 60.0);
        vo.setId(plan == null ? null : plan.getId());
        vo.setTargetMinutes(target);
        vo.setRemark(plan == null ? null : plan.getRemark());
        vo.setStudiedMinutes(studiedMinutes);
        vo.setProgressPercent(target <= 0 ? 0 : Math.min(100, (int) Math.round(studiedMinutes * 100.0 / target)));
        vo.setAchieved(target > 0 && studiedMinutes >= target);
        return vo;
    }
}
