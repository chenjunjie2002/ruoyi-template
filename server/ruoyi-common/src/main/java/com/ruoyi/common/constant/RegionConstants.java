package com.ruoyi.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** 行政区划的编码和菜单权限。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RegionConstants {
    /** 省级地区使用的虚拟上级代码 */
    public static final String ROOT = "0";
    /** 六位行政区划代码校验规则，首位不能为零 */
    public static final String CODE = "[1-9][0-9]{5}";
    /** 六位邮政编码校验规则，允许前导零 */
    public static final String POSTAL_CODE = "[0-9]{6}";
    /** 上级地区代码校验规则，接受虚拟根或行政区划代码 */
    public static final String PARENT_CODE = ROOT + "|" + CODE;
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
