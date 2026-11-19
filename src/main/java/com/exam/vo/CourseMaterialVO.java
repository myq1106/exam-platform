package com.exam.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程资料展示对象。
 *
 * @author exam
 */
@Data
public class CourseMaterialVO implements Serializable {

    private Long id;

    private Long courseId;

    private String courseName;

    private String title;

    private String description;

    private String fileName;

    private String fileUrl;

    private Long uploaderId;

    private String uploaderName;

    private LocalDateTime createTime;
}
