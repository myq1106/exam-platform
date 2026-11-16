package com.exam.event;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 考试领域事件发布器：解耦答题模块与画像更新、消息推送等下游逻辑。
 *
 * <p>生产环境可在此替换为 Kafka / RocketMQ 投递，实现真正的分布式事件流。</p>
 *
 * @author exam
 */
@Component
@RequiredArgsConstructor
public class ExamEventPublisher {

    private final ApplicationEventPublisher publisher;

    public void publishSubmitted(Long recordId, Long paperId, Long studentId, BigDecimal objectiveScore) {
        publisher.publishEvent(new ExamSubmittedEvent(recordId, paperId, studentId, objectiveScore));
    }

    public void publishGraded(Long recordId, Long paperId, Long studentId, BigDecimal totalScore) {
        publisher.publishEvent(new ExamGradedEvent(recordId, paperId, studentId, totalScore));
    }
}
