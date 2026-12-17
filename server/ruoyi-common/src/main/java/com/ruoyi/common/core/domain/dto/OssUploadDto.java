package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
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

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class OssUploadDto {
    @NotBlank
    @Size(max = Constants.OSS_FILE_NAME_MAX_LENGTH)
    private String fileName;

    @NotBlank
    @Pattern(regexp = com.ruoyi.common.constant.FileConstants.SOURCE_PATTERN)
    private String sourceKey;

    @Pattern(regexp = "[a-f0-9]{32}")
    private String uploadId;

    @Positive
    @Max(Constants.OSS_MAX_BYTES)
    private Long fileSize;
}
