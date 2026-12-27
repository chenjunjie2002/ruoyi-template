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

/** 重命名文件的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileRenameDto {
    /** 文件资源编号 */
    @NotBlank
    @Size(max = 32)
    private String fileId;

    /** 新文件名，必须保留原扩展名 */
    @NotBlank
    @Pattern(regexp = FileConstants.FILE_NAME_PATTERN, message = "文件名含有非法字符或长度超出限制")
    private String fileName;

    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
}
