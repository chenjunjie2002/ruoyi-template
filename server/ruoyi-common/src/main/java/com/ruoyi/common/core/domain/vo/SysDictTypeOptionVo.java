package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 字典类型选择项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictTypeOptionVo {
    /**
     * 字典类型编号
     *
     * @required
     * @NotNull
     */
    private String dictId;
    /**
     * 字典类型标识，例如 sys_user_sex
     *
     * @required
     * @Nullable
     */
    private String dictType;
    /**
     * 字典名称
     *
     * @required
     * @Nullable
     */
    private String dictName;
    /**
     * 字典类型状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
}
