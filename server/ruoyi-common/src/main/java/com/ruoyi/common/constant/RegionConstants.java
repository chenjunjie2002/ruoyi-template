package com.ruoyi.common.constant;

/** 行政区划的层级、编码和菜单权限。 */
public final class RegionConstants {
    private RegionConstants() {
    }

    public static final String NOT_DELETED = "0";
    public static final String ROOT = "0";
    public static final int PROVINCE = 1;
    public static final int CITY = 2;
    public static final int COUNTY = 3;
    public static final String CODE = "[1-9][0-9]{5}";
    public static final String POSTAL_CODE = "[0-9]{6}";
    public static final String PARENT_CODE = ROOT + "|" + CODE;
    public static final String ENABLED = "0";
    public static final String DISABLED = "1";
    public static final String STATE = ENABLED + "|" + DISABLED;

    public static final String LIST = "system:region:list";
    public static final String QUERY = "system:region:query";
    public static final String ADD = "system:region:add";
    public static final String EDIT = "system:region:edit";
    public static final String STATUS = "system:region:status";
}
