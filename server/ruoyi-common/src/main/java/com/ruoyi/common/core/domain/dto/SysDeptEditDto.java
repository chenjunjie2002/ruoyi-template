package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改部门。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDeptEditDto {
    @NotNull
    @PositiveOrZero
    private Integer version;
    @NotBlank(message = "部门编号不能为空")
    private String deptId;
    @NotBlank(message = "上级部门不能为空")
    private String parentId;
    @NotBlank(message = "部门名称不能为空")
    @Size(min = 0, max = 30, message = "部门名称长度不能超过30个字符")
    private String deptName;
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer orderNum;
    @Size(min = 0, max = 20, message = "负责人长度不能超过20个字符")
    private String leader;
    @Size(min = 0, max = 11, message = "联系电话长度不能超过11个字符")
    private String phone;
    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过50个字符")
    private String email;
    private String status;
}
