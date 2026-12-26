package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 分配角色数据权限。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleScopeDto {
    @NotNull
    @PositiveOrZero
    private Integer version;
    @NotBlank
    private String roleId;
    @NotBlank
    private String dataScope;
    private boolean deptCheckStrictly;
    @NotNull
    private String[] deptIds;
}
