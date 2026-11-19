package com.exam.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 课程资料保存入参。
 *
 * @author exam
 */
@Data
public class CourseMaterialSaveReq {

    @NotNull(message = "请选择课程")
    private Long courseId;

    @NotBlank(message = "请输入资料标题")
    @Size(max = 200, message = "资料标题最多 200 字")
    private String title;

    @Size(max = 500, message = "资料说明最多 500 字")
    private String description;

    @NotBlank(message = "请上传文件")
    private String fileName;

    @NotBlank(message = "请上传文件")
    private String fileUrl;
}
