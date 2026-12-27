package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 角色选择项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleOptionVo {
    /** 角色编号 */
    private String roleId;
    /** 角色名称 */
    private String roleName;
    /** 角色权限字符 */
    private String roleKey;
    /** 角色显示顺序，值越小越靠前 */
    private Integer roleSort;
    /**
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    private String dataScope;
    /**
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 是否为内置管理员角色 */
    private boolean admin;
}
