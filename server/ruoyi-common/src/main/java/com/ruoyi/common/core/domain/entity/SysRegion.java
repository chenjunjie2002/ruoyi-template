package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

/**
 * 地区管理
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_region`")
public class SysRegion extends BaseEntity {
    /**
     * 行政区划代码
     */
    @TableId(value = "id", type = IdType.INPUT)
    @Size(max = 6, message = "行政区划代码最大长度要小于 6")
    private String id;

    /**
     * 上级代码（0为根），关联 sys_region.id
     */
    @TableField(value = "`sys_region_id`")
    @Size(max = 6, message = "上级代码（0为根），关联 sys_region.id最大长度要小于 6")
    @NotBlank(message = "上级代码（0为根），关联 sys_region.id不能为空")
    private String sysRegionId;

    /**
     * 地区名称
     */
    @TableField(value = "`region_name`")
    @Size(max = 100, message = "地区名称最大长度要小于 100")
    @NotBlank(message = "地区名称不能为空")
    private String regionName;

    /**
     * 行政区划层级
     *
     * @see com.ruoyi.common.enums.RegionLevel
     */
    @TableField(value = "`region_level`")
    @NotNull(message = "行政级别（1省 2市 3区县）不能为null")
    private Integer regionLevel;

    /**
     * 显示顺序
     */
    @TableField(value = "`order_num`")
    @NotNull(message = "显示顺序不能为null")
    private Integer orderNum;

    /**
     * 地区状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "状态（0正常 1停用）最大长度要小于 1")
    @NotBlank(message = "状态（0正常 1停用）不能为空")
    private String status;

    /**
     * 地区简称
     */
    @TableField(value = "`region_abbr`")
    @Size(max = 8, message = "地区简称最大长度要小于 8")
    private String regionAbbr;

    /**
     * 默认邮编
     */
    @TableField(value = "`postal_code`")
    @Size(max = 6, message = "默认邮编最大长度要小于 6")
    private String postalCode;

    /**
     * 中心经度（GCJ-02）
     */
    @TableField(value = "`center_longitude`")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal centerLongitude;

    /**
     * 中心纬度（GCJ-02）
     */
    @TableField(value = "`center_latitude`")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal centerLatitude;

    /** 行政区划代码对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 上级代码对应的数据库列名 */
    public static final String COL_SYS_REGION_ID = "sys_region_id";
    /** 地区名称对应的数据库列名 */
    public static final String COL_REGION_NAME = "region_name";
    /** 行政级别对应的数据库列名 */
    public static final String COL_REGION_LEVEL = "region_level";
    /** 显示顺序对应的数据库列名 */
    public static final String COL_ORDER_NUM = "order_num";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 地区简称对应的数据库列名 */
    public static final String COL_REGION_ABBR = "region_abbr";
    /** 默认邮编对应的数据库列名 */
    public static final String COL_POSTAL_CODE = "postal_code";
    /** 中心经度对应的数据库列名 */
    public static final String COL_CENTER_LONGITUDE = "center_longitude";
    /** 中心纬度对应的数据库列名 */
    public static final String COL_CENTER_LATITUDE = "center_latitude";
}