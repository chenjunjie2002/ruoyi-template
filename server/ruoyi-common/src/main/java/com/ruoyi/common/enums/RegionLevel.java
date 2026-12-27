package com.ruoyi.common.enums;

import com.ruoyi.common.constant.RegionConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 行政区划树的层级。 */
@Getter
@AllArgsConstructor
public enum RegionLevel implements IEnums<String, Integer> {
    /** 省级（1） */
    PROVINCE("省级", RegionConstants.PROVINCE),
    /** 市级（2） */
    CITY("市级", RegionConstants.CITY),
    /** 区县级（3） */
    COUNTY("区县级", RegionConstants.COUNTY);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;
}
