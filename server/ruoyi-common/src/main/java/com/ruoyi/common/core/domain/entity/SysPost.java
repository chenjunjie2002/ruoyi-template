package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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

/**
 * 岗位信息表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_post`")
public class SysPost extends BaseEntity {
    /**
     * 岗位ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "岗位ID最大长度要小于 32")
    private String id;

    /**
     * 岗位编码
     */
    @TableField(value = "`post_code`")
    @Size(max = 64, message = "岗位编码最大长度要小于 64")
    @NotBlank(message = "岗位编码不能为空")
    private String postCode;

    /**
     * 岗位名称
     */
    @TableField(value = "`post_name`")
    @Size(max = 50, message = "岗位名称最大长度要小于 50")
    @NotBlank(message = "岗位名称不能为空")
    private String postName;

    /**
     * 显示顺序
     */
    @TableField(value = "`post_sort`")
    @NotNull(message = "显示顺序不能为null")
    private Integer postSort;

    /**
     * 岗位状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "状态（0正常 1停用）最大长度要小于 1")
    @NotBlank(message = "状态（0正常 1停用）不能为空")
    private String status;

    /** 岗位选项是否已勾选 */
    @TableField(exist = false)
    private boolean flag;

    /** 岗位编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 岗位编码对应的数据库列名 */
    public static final String COL_POST_CODE = "post_code";
    /** 岗位名称对应的数据库列名 */
    public static final String COL_POST_NAME = "post_name";
    /** 显示顺序对应的数据库列名 */
    public static final String COL_POST_SORT = "post_sort";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
}