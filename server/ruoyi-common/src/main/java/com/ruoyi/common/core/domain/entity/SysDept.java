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

import java.util.ArrayList;
import java.util.List;

/**
 * 部门表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_dept`")
public class SysDept extends BaseEntity {
    /**
     * 部门id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "部门id最大长度要小于 32")
    private String id;

    /**
     * 父部门id，关联 sys_dept.id
     */
    @TableField(value = "`sys_dept_id`")
    @Size(max = 32, message = "父部门id，关联 sys_dept.id最大长度要小于 32")
    private String sysDeptId;

    /**
     * 祖级列表，容纳多层雪花 ID
     */
    @TableField(value = "`ancestors`")
    @Size(max = 2048, message = "祖级列表，容纳多层雪花 ID最大长度要小于 2048")
    private String ancestors;

    /**
     * 部门名称
     */
    @TableField(value = "`dept_name`")
    @Size(max = 30, message = "部门名称最大长度要小于 30")
    private String deptName;

    /**
     * 显示顺序
     */
    @TableField(value = "`order_num`")
    private Integer orderNum;

    /**
     * 负责人
     */
    @TableField(value = "`leader`")
    @Size(max = 20, message = "负责人最大长度要小于 20")
    private String leader;

    /**
     * 联系电话
     */
    @TableField(value = "`phone`")
    @Size(max = 11, message = "联系电话最大长度要小于 11")
    private String phone;

    /**
     * 邮箱
     */
    @TableField(value = "`email`")
    @Size(max = 50, message = "邮箱最大长度要小于 50")
    private String email;

    /**
     * 部门状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "部门状态（0正常 1停用）最大长度要小于 1")
    private String status;

    /** 上级部门名称 */
    @TableField(exist = false)
    private String parentName;

    /** 当前部门的直接下级部门 */
    @TableField(exist = false)
    private List<SysDept> children = new ArrayList<SysDept>();

    /** 部门编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 父部门编号对应的数据库列名 */
    public static final String COL_SYS_DEPT_ID = "sys_dept_id";
    /** 祖级列表对应的数据库列名 */
    public static final String COL_ANCESTORS = "ancestors";
    /** 部门名称对应的数据库列名 */
    public static final String COL_DEPT_NAME = "dept_name";
    /** 显示顺序对应的数据库列名 */
    public static final String COL_ORDER_NUM = "order_num";
    /** 负责人对应的数据库列名 */
    public static final String COL_LEADER = "leader";
    /** 联系电话对应的数据库列名 */
    public static final String COL_PHONE = "phone";
    /** 邮箱对应的数据库列名 */
    public static final String COL_EMAIL = "email";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
}