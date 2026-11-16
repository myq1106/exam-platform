package com.exam.event;

import java.math.BigDecimal;

/**
 * 阅卷完成事件：答题记录全部批阅完成、总分重算后发布。
 *
 * @param recordId   答题记录 id
 * @param paperId    试卷 id
 * @param studentId  学生 id
 * @param totalScore 最终总分
 */
public record ExamGradedEvent(Long recordId, Long paperId, Long studentId, BigDecimal totalScore) {
}
