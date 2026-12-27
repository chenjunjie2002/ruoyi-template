package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 系统参数查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysConfigQueryPojo {
    /** 参数名称关键字 */
    private String configName;
    /** 参数键名关键字 */
    private String configKey;
    /**
     * 是否为系统内置参数
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    private String configType;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
    /** 系统参数编号 */
    private String filterConfigId;
    /** 参数键值关键字 */
    private String filterConfigValue;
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
