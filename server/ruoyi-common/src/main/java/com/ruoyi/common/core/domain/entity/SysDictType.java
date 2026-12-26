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
 * 字典类型表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_dict_type`")
public class SysDictType extends BaseEntity {
    /**
     * 字典主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "字典主键最大长度要小于 32")
    private String id;

    /**
     * 字典名称
     */
    @TableField(value = "`dict_name`")
    @Size(max = 100, message = "字典名称最大长度要小于 100")
    private String dictName;

    /**
     * 字典类型
     */
    @TableField(value = "`dict_type`")
    @Size(max = 100, message = "字典类型最大长度要小于 100")
    private String dictType;

    /**
     * 状态（0正常 1停用）
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "状态（0正常 1停用）最大长度要小于 1")
    private String status;

    public static final String COL_ID = "id";
    public static final String COL_DICT_NAME = "dict_name";
    public static final String COL_DICT_TYPE = "dict_type";
    public static final String COL_STATUS = "status";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_REMARK = "remark";
    public static final String COL_VERSION = "version";
    public static final String COL_DEL_FLAG = "del_flag";
}