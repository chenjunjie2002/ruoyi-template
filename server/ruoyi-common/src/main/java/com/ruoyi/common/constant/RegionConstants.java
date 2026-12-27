package com.ruoyi.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** 行政区划的层级、编码和菜单权限。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RegionConstants {
    /** 省级地区使用的虚拟上级代码 */
    public static final String ROOT = "0";
    /** 省级行政区划层级 */
    public static final int PROVINCE = 1;
    /** 地市级行政区划层级 */
    public static final int CITY = 2;
    /** 区县级行政区划层级 */
    public static final int COUNTY = 3;
    /** 六位行政区划代码校验规则，首位不能为零 */
    public static final String CODE = "[1-9][0-9]{5}";
    /** 六位邮政编码校验规则，允许前导零 */
    public static final String POSTAL_CODE = "[0-9]{6}";
    /** 上级地区代码校验规则，接受虚拟根或行政区划代码 */
    public static final String PARENT_CODE = ROOT + "|" + CODE;
    /** 地区已启用 */
    public static final String ENABLED = "0";
    /** 地区已停用，保留历史选择的回显 */
    public static final String DISABLED = "1";
    /** 地区状态字段允许的取值规则 */
    public static final String STATE = ENABLED + "|" + DISABLED;

    /** 查询地区管理列表的权限 */
    public static final String LIST = "system:region:list";
    /** 查看地区详情的权限 */
    public static final String QUERY = "system:region:query";
    /** 新增行政区划的权限 */
    public static final String ADD = "system:region:add";
    /** 修改行政区划资料的权限 */
    public static final String EDIT = "system:region:edit";
    /** 切换地区启停状态的权限 */
    public static final String STATUS = "system:region:status";
}
