package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 字典类型列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysDictTypeListDto extends BasePageDto {
    /** 字典名称关键字 */
    private String dictName;
    /** 字典类型标识，例如 sys_user_sex */
    private String dictType;
    /**
     * 字典类型状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 创建起始日期（含当日） */
    private String beginTime;
    /** 创建截止日期（含当日） */
    private String endTime;
    /** 字典类型编号 */
    private String filterDictId;
    /** 备注关键字 */
    private String filterRemark;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
}
