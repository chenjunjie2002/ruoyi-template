package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.annotation.EnumCode;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.enums.FileSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 申请单文件上传凭据的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileUploadDto {
    /** 包含扩展名的原文件名，头像只允许 PNG，公告只允许图片 */
    @NotBlank
    @Size(max = Constants.FILE_NAME_MAX_LENGTH)
    private String fileName;

    /**
     * 文件上传来源
     *
     * @see com.ruoyi.common.enums.FileSource
     */
    @NotBlank
    @EnumCode(value = FileSource.class, message = "文件上传来源无效")
    private String sourceKey;

    /** 客户端上传任务编号，32 位小写十六进制字符串 */
    @Pattern(regexp = FileConstants.UPLOAD_ID_PATTERN)
    private String uploadId;

    /** 文件原始字节数，任务上传时与 uploadId 一起提交，最大 10 MiB */
    @Positive
    @Max(Constants.FILE_MAX_BYTES)
    private Long fileSize;
}
