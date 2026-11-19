package com.exam.event;

import com.exam.cache.StatisticsCache;
import com.exam.entity.Paper;
import com.exam.service.GrowthService;
import com.exam.service.NotificationService;
import com.exam.service.PaperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 考试领域事件监听器：在事务提交后异步处理画像更新、消息推送等副作用。
 *
 * <p>使用 {@link TransactionalEventListener} 保证只在交卷 / 阅卷事务提交成功后才触发，
 * 避免「数据未落库却已推送消息」的不一致问题。</p>
 *
 * @author exam
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamEventListener {

    private final NotificationService notificationService;
    private final PaperService paperService;
    private final StatisticsCache statisticsCache;
    private final GrowthService growthService;

    @Async("examEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSubmitted(ExamSubmittedEvent event) {
        log.info("[事件] 交卷成功 record={}, paper={}, student={}, 客观题得分={}；触发画像更新 / 消息推送",
                event.recordId(), event.paperId(), event.studentId(), event.objectiveScore());
        // 有新交卷，学情统计缓存失效
        statisticsCache.evict(event.paperId());
        // 通知教师待批阅
        Paper paper = paperService.getById(event.paperId());
        if (paper != null) {
            notificationService.notifyUser(paper.getTeacherId(), "有新的答卷待批阅",
                    "有学生提交了《" + paper.getPaperName() + "》的答卷，请及时批阅主观题。", 3, event.paperId());
        }
        // 学习成长：完成一次考试奖励积分，并评估成就
        growthService.awardPoints(event.studentId(), 2, 10, "完成一次考试", event.paperId());
        growthService.evaluateAchievements(event.studentId());
    }

    @Async("examEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onGraded(ExamGradedEvent event) {
        log.info("[事件] 阅卷完成 record={}, paper={}, student={}, 总分={}；触发成绩通知 / 画像更新",
                event.recordId(), event.paperId(), event.studentId(), event.totalScore());
        // 有阅卷完成，学情统计缓存失效
        statisticsCache.evict(event.paperId());
        Paper paper = paperService.getById(event.paperId());
        String paperName = paper == null ? "试卷" : paper.getPaperName();
        notificationService.notifyGraded(event.studentId(), event.recordId(), paperName, event.totalScore());
        // 学习成长：按成绩发放奖励积分，并评估成就
        growthService.awardPoints(event.studentId(), 3, scoreBonus(event.totalScore()),
                "考试成绩奖励", event.recordId());
        growthService.evaluateAchievements(event.studentId());
    }

    /** 依据总分计算成绩奖励积分。 */
    private int scoreBonus(BigDecimal totalScore) {
        if (totalScore != null && totalScore.compareTo(new BigDecimal("90")) >= 0) {
            return 50;
        }
        if (totalScore != null && totalScore.compareTo(new BigDecimal("60")) >= 0) {
            return 20;
        }
        return 5;
    }
}
