package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.FileConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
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
public class FileRenameDto {
    @NotBlank
    @Size(max = 32)
    private String fileId;

    @NotBlank
    @Pattern(regexp = FileConstants.FILE_NAME_PATTERN, message = "文件名含有非法字符或长度超出限制")
    private String fileName;

    @NotNull
    @PositiveOrZero
    private Integer version;
}
