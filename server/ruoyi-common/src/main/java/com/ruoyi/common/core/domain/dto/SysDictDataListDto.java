package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 字典数据列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysDictDataListDto extends BasePageDto {
    /** 字典类型标识，例如 sys_user_sex */
    private String dictType;
    /** 字典标签关键字 */
    private String dictLabel;
    /**
     * 字典项状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 字典项编号 */
    private String filterDictCode;
    /** 字典键值关键字 */
    private String filterDictValue;
    /** 字典项显示顺序，值越小越靠前 */
    private Long filterDictSort;
    /** 备注关键字 */
    private String filterRemark;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 自定义 CSS 类名关键字 */
    private String filterCssClass;
    /**
     * 字典标签的列表显示样式
     *
     * @see com.ruoyi.common.enums.DictListClass
     */
    private String filterListClass;
    /**
     * 是否为默认字典项
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    private String filterIsDefault;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
}
