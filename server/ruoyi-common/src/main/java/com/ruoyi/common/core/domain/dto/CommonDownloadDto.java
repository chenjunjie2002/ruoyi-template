package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 临时下载文件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CommonDownloadDto {
    /** 下载目录内的临时文件名 */
    @NotBlank
    private String fileName;
    /** 下载后是否删除服务端临时文件，默认 false */
    private boolean delete;
}
