package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 上传文件到本地存储的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class LocalFileUploadDto {
    /** 上传凭据中的 ticket，仅用于写入文件 */
    @NotBlank
    @Size(max = 36)
    private String ticket;

    /** Base64 编码的文件内容，不带数据 URL 前缀，原文件最多 10 MiB */
    @NotEmpty
    @Size(max = Constants.FILE_MAX_BYTES)
    private byte[] file;
}
