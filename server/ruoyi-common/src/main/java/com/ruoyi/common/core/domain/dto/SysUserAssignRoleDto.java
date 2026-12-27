package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 分配用户角色。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserAssignRoleDto {
    /** 用户编号 */
    @NotBlank
    private String userId;
    /** 打开授权页面时读取的用户版本号 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 保存后的完整角色编号列表，空数组表示清空授权 */
    private String[] roleIds;
}
