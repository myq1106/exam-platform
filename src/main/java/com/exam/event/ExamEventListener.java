package com.exam.event;

import lombok.extern.slf4j.Slf4j;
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
public class ExamEventListener {

    @Async("examEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSubmitted(ExamSubmittedEvent event) {
        log.info("[事件] 交卷成功 record={}, paper={}, student={}, 客观题得分={}；触发画像更新 / 消息推送",
                event.recordId(), event.paperId(), event.studentId(), event.objectiveScore());
        // TODO: 更新学习画像、通知教师待批阅等下游逻辑
    }

    @Async("examEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onGraded(ExamGradedEvent event) {
        log.info("[事件] 阅卷完成 record={}, paper={}, student={}, 总分={}；触发成绩通知 / 画像更新",
                event.recordId(), event.paperId(), event.studentId(), event.totalScore());
        // TODO: 推送成绩通知给学生等下游逻辑
    }
}
