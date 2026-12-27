package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 角色启停。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleStatusDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 角色编号 */
    @NotBlank
    private String roleId;
    /**
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @NotBlank
    private String status;
}
