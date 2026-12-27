package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 用户查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserQueryPojo {
    /** 指定用户编号，传 0 时不限用户 */
    private String userId;
    /** 所属部门编号，包含下级部门，传 0 时不限部门 */
    private String deptId;
    /** 用户登录账号关键字 */
    private String userName;
    /** 手机号码关键字 */
    private String phonenumber;
    /**
     * 账号状态
     *
     * @see com.ruoyi.common.enums.UserStatus
     */
    private String status;
    /** 精确匹配的用户编号 */
    private String filterUserId;
    /** 用户昵称关键字 */
    private String filterNickName;
    /** 精确匹配所属部门编号，不含下级部门 */
    private String filterDeptId;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /**
     * 用户类型
     *
     * @see com.ruoyi.common.enums.UserType
     */
    private String filterUserType;
    /** 邮箱地址关键字 */
    private String filterEmail;
    /**
     * 用户性别
     *
     * @see com.ruoyi.common.enums.UserSex
     */
    private String filterSex;
    /** 头像访问地址关键字 */
    private String filterAvatar;
    /**
     * 是否已设置密码
     *
     * @see com.ruoyi.common.enums.BinaryFlag
     */
    private String filterPasswordSet;
    /** 最近一次登录的 IP 地址关键字 */
    private String filterLoginIp;
    /** 最近登录起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginLoginDate;
    /** 最近登录截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endLoginDate;
    /** 密码更新起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginPwdUpdateDate;
    /** 密码更新截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endPwdUpdateDate;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
    /** 备注关键字 */
    private String filterRemark;
    /** 创建起始日期（含当日） */
    private String beginTime;
    /** 创建截止日期（含当日） */
    private String endTime;
    /** 角色编号 */
    private String roleId;
    /** 服务端批量校验数据权限时限定的记录编号 */
    private List<String> scopeIds;
    /** 服务端按当前用户权限计算的数据范围 */
    private DataScopePojo scope;
}
