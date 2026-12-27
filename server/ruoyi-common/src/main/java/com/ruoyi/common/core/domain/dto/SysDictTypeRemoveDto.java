package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 删除字典类型的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictTypeRemoveDto {
    /** 待删除的字典类型编号列表 */
    @NotEmpty
    private String[] dictIds;
}
