package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 删除指定登录日志的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLogininforRemoveDto {
    /** 待删除的登录日志编号列表 */
    @NotEmpty
    private String[] infoIds;
}
