package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 本地资源下载。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CommonResourceDownloadDto {
    /** 本地资源路径，包含资源访问前缀 */
    @NotBlank
    private String resource;
}
