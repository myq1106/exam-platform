package com.exam.event;

import java.math.BigDecimal;

/**
 * 交卷事件：学生交卷、客观题自动判分完成后发布。
 *
 * @param recordId       答题记录 id
 * @param paperId        试卷 id
 * @param studentId      学生 id
 * @param objectiveScore 客观题得分
 */
public record ExamSubmittedEvent(Long recordId, Long paperId, Long studentId, BigDecimal objectiveScore) {
}
