package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 参数配置表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_config`")
public class SysConfig extends BaseEntity {
    /**
     * 参数主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "参数主键最大长度要小于 32")
    private String id;

    /**
     * 参数名称
     */
    @TableField(value = "`config_name`")
    @Size(max = 100, message = "参数名称最大长度要小于 100")
    private String configName;

    /**
     * 参数键名
     */
    @TableField(value = "`config_key`")
    @Size(max = 100, message = "参数键名最大长度要小于 100")
    private String configKey;

    /**
     * 参数键值
     */
    @TableField(value = "`config_value`")
    @Size(max = 500, message = "参数键值最大长度要小于 500")
    private String configValue;

    /**
     * 系统内置（Y是 N否）
     */
    @TableField(value = "`config_type`")
    @Size(max = 1, message = "系统内置（Y是 N否）最大长度要小于 1")
    private String configType;

    public static final String COL_ID = "id";
    public static final String COL_CONFIG_NAME = "config_name";
    public static final String COL_CONFIG_KEY = "config_key";
    public static final String COL_CONFIG_VALUE = "config_value";
    public static final String COL_CONFIG_TYPE = "config_type";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_REMARK = "remark";
    public static final String COL_VERSION = "version";
    public static final String COL_DEL_FLAG = "del_flag";
}