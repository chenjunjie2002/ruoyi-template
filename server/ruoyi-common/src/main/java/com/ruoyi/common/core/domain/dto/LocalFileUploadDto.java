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

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class LocalFileUploadDto {
    @NotBlank
    @Size(max = 36)
    private String ticket;

    @NotEmpty
    @Size(max = Constants.FILE_MAX_BYTES)
    private byte[] file;
}
