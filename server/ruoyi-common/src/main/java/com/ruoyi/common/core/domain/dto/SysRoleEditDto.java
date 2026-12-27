package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改角色。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleEditDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 角色编号 */
    @NotBlank(message = "角色编号不能为空")
    private String roleId;
    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(min = 0, max = 30, message = "角色名称长度不能超过30个字符")
    private String roleName;
    /** 角色权限字符 */
    @NotBlank(message = "权限字符不能为空")
    @Size(min = 0, max = 100, message = "权限字符长度不能超过100个字符")
    @Pattern(regexp = "^[a-zA-Z0-9:_|-]*$", message = "权限字符只能包含字母、数字、冒号、下划线和横竖线")
    private String roleKey;
    /** 角色显示顺序，值越小越靠前 */
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer roleSort;
    /**
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    private String dataScope;
    /** 菜单树勾选时是否联动父子节点 */
    private boolean menuCheckStrictly;
    /** 部门树勾选时是否联动父子节点 */
    private boolean deptCheckStrictly;
    /**
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 授权的菜单编号列表 */
    @NotNull(message = "菜单权限不能为空")
    private String[] menuIds;
    /** 备注 */
    private String remark;
}
