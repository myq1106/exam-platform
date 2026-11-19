package com.exam.service;

import com.exam.dto.req.PracticeReq;
import com.exam.vo.PaperDetailVO;

/**
 * 学生自主练习 Service：章节练习、每日一练、错题重练。
 *
 * @author exam
 */
public interface PracticeService {

    /**
     * 章节练习：按知识点 / 难度随机抽题生成练习卷。
     */
    PaperDetailVO chapterPractice(PracticeReq req);

    /**
     * 每日一练：随机抽取已审核题目生成练习卷。
     */
    PaperDetailVO dailyPractice();

    /**
     * 错题重练：根据错题本生成练习卷。
     */
    PaperDetailVO wrongPractice();

    /**
     * 智能推荐练习：按薄弱知识点推荐题目生成练习卷。
     */
    PaperDetailVO recommendPractice();
}
