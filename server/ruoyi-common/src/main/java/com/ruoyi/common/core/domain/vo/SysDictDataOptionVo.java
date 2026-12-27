package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 表单和列表使用的字典选项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictDataOptionVo {
    /** 字典项编号 */
    private String dictCode;
    /** 字典项显示顺序，值越小越靠前 */
    private Long dictSort;
    /** 字典标签，用于显示 */
    private String dictLabel;
    /** 字典键值，用于业务取值 */
    private String dictValue;
    /** 字典类型标识，例如 sys_user_sex */
    private String dictType;
    /** 自定义 CSS 类名 */
    private String cssClass;
    /**
     * 字典标签的列表显示样式
     *
     * @see com.ruoyi.common.enums.DictListClass
     */
    private String listClass;
    /**
     * 是否为默认字典项
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    private String isDefault;
    /**
     * 字典项状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 备注 */
    private String remark;
}
