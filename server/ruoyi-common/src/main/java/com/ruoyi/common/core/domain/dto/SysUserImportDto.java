package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 用户导入文件与已存在用户的处理方式。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserImportDto {
    /** Excel 文件的 Base64 文本，不带数据 URL 前缀，解码后最多 10 MiB */
    @NotEmpty
    @Size(max = Constants.FILE_MAX_BYTES)
    private byte[] file;
    /** 是否更新已存在的同名账号，默认 false */
    private boolean updateSupport;
}
