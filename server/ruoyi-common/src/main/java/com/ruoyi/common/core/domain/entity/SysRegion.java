package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.Version;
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
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 地区管理
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_region`")
public class SysRegion extends BaseEntity implements Serializable {
    /**
     * 行政区划代码
     */
    @TableId(value = "region_code", type = IdType.INPUT)
    @Size(max = 6,message = "行政区划代码最大长度要小于 6")
    @NotBlank(message = "行政区划代码不能为空")
    private String regionCode;

    /**
     * 上级代码（0为根）
     */
    @TableField(value = "`parent_code`")
    @Size(max = 6,message = "上级代码（0为根）最大长度要小于 6")
    @NotBlank(message = "上级代码（0为根）不能为空")
    private String parentCode;

    /**
     * 地区名称
     */
    @TableField(value = "`region_name`")
    @Size(max = 100,message = "地区名称最大长度要小于 100")
    @NotBlank(message = "地区名称不能为空")
    private String regionName;

    /**
     * 行政级别（1省 2市 3区县）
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
     * 状态（0正常 1停用）
     */
    @TableField(value = "`status`")
    @Size(max = 1,message = "状态（0正常 1停用）最大长度要小于 1")
    @NotBlank(message = "状态（0正常 1停用）不能为空")
    private String status;

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField(value = "`version`")
    @NotNull(message = "乐观锁版本号不能为null")
    private Integer version;

    /**
     * 地区简称
     */
    @TableField(value = "`region_abbr`")
    @Size(max = 8,message = "地区简称最大长度要小于 8")
    private String regionAbbr;

    /**
     * 默认邮编
     */
    @TableField(value = "`postal_code`")
    @Size(max = 6,message = "默认邮编最大长度要小于 6")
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

    public static final String COL_REGION_CODE = "region_code";

    public static final String COL_PARENT_CODE = "parent_code";

    public static final String COL_REGION_NAME = "region_name";

    public static final String COL_REGION_LEVEL = "region_level";

    public static final String COL_ORDER_NUM = "order_num";

    public static final String COL_STATUS = "status";

    public static final String COL_VERSION = "version";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_REMARK = "remark";

    public static final String COL_REGION_ABBR = "region_abbr";

    public static final String COL_POSTAL_CODE = "postal_code";

    public static final String COL_CENTER_LONGITUDE = "center_longitude";

    public static final String COL_CENTER_LATITUDE = "center_latitude";
}
