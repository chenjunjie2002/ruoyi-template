package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 角色查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleQueryPojo {
    /** 角色编号 */
    private String roleId;
    /** 角色名称关键字 */
    private String roleName;
    /** 角色权限字符关键字 */
    private String roleKey;
    /**
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 创建起始日期（含当日） */
    private String beginTime;
    /** 创建截止日期（含当日） */
    private String endTime;
    /** 角色编号 */
    private String filterRoleId;
    /** 角色显示顺序，值越小越靠前 */
    private Integer filterRoleSort;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /**
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    private String filterDataScope;
    /**
     * 菜单树勾选时是否联动父子节点
     *
     * @see com.ruoyi.common.enums.BinaryFlag
     */
    private String filterMenuCheckStrictly;
    /**
     * 部门树勾选时是否联动父子节点
     *
     * @see com.ruoyi.common.enums.BinaryFlag
     */
    private String filterDeptCheckStrictly;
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
    /** 服务端批量校验数据权限时限定的记录编号 */
    private List<String> scopeIds;
    /** 服务端按当前用户权限计算的数据范围 */
    private DataScopePojo scope;
}
