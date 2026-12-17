package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

    @NotNull
    private Boolean avatar;
}
