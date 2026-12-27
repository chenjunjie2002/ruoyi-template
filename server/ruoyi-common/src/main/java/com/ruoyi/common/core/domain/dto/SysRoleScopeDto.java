package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 分配角色数据权限。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleScopeDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 角色编号 */
    @NotBlank
    private String roleId;
    /**
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    @NotBlank
    private String dataScope;
    /** 部门树勾选时是否联动父子节点 */
    private boolean deptCheckStrictly;
    /** 数据权限关联的部门编号列表，无选中部门时提交空数组 */
    @NotNull
    private String[] deptIds;
}
