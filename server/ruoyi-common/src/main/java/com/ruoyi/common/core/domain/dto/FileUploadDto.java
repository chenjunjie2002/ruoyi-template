package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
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
public class FileUploadDto {
    @NotBlank
    @Size(max = Constants.FILE_NAME_MAX_LENGTH)
    private String fileName;

    @NotBlank
    @Pattern(regexp = FileConstants.SOURCE_PATTERN)
    private String sourceKey;

    @Pattern(regexp = FileConstants.UPLOAD_ID_PATTERN)
    private String uploadId;

    @Positive
    @Max(Constants.FILE_MAX_BYTES)
    private Long fileSize;
}
