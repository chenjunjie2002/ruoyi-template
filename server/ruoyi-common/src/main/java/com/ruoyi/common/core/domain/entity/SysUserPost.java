package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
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
 * 用户与岗位关联表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_user_post`")
public class SysUserPost extends BaseEntity {
    /**
     * 用户ID，关联 sys_user.id
     */
    @TableField("sys_user_id")
    @Size(max = 32, message = "用户ID，关联 sys_user.id最大长度要小于 32")
    @NotBlank(message = "用户ID，关联 sys_user.id不能为空")
    private String sysUserId;

    /**
     * 岗位ID，关联 sys_post.id
     */
    @TableField("sys_post_id")
    @Size(max = 32, message = "岗位ID，关联 sys_post.id最大长度要小于 32")
    @NotBlank(message = "岗位ID，关联 sys_post.id不能为空")
    private String sysPostId;

    /** 用户编号对应的数据库列名 */
    public static final String COL_SYS_USER_ID = "sys_user_id";
    /** 岗位编号对应的数据库列名 */
    public static final String COL_SYS_POST_ID = "sys_post_id";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
}