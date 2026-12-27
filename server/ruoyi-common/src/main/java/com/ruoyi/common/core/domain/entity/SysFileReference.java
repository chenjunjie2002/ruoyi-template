package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 文件引用
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_file_reference`")
public class SysFileReference extends BaseEntity {
    /**
     * 引用编号
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "引用编号最大长度要小于 32")
    private String id;

    /**
     * 文件编号，关联 sys_file_resource.id
     */
    @TableField(value = "`sys_file_resource_id`")
    @Size(max = 32, message = "文件编号，关联 sys_file_resource.id最大长度要小于 32")
    @NotBlank(message = "文件编号，关联 sys_file_resource.id不能为空")
    private String sysFileResourceId;

    /**
     * 引用文件的业务类型
     *
     * @see com.ruoyi.common.enums.FileBusinessType
     */
    @TableField(value = "`business_type`")
    @Size(max = 24, message = "业务类型最大长度要小于 24")
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 业务编号
     */
    @TableField(value = "`business_id`")
    @Size(max = 32, message = "业务编号最大长度要小于 32")
    @NotBlank(message = "业务编号不能为空")
    private String businessId;

    /** 引用编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 文件编号对应的数据库列名 */
    public static final String COL_SYS_FILE_RESOURCE_ID = "sys_file_resource_id";
    /** 业务类型对应的数据库列名 */
    public static final String COL_BUSINESS_TYPE = "business_type";
    /** 业务编号对应的数据库列名 */
    public static final String COL_BUSINESS_ID = "business_id";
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
}