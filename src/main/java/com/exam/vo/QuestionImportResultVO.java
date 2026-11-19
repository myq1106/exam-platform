package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 题目 Excel 导入结果。
 *
 * @author exam
 */
@Data
public class QuestionImportResultVO implements Serializable {

    /** 成功导入条数 */
    private int successCount;

    /** 失败条数 */
    private int failCount;

    /** 失败原因（按行） */
    private List<String> errors = new ArrayList<>();
}
