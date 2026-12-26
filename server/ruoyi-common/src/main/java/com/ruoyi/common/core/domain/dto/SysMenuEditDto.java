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

/** 修改菜单。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysMenuEditDto {
    @NotNull
    @PositiveOrZero
    private Integer version;
    @NotBlank(message = "菜单编号不能为空")
    private String menuId;
    @NotBlank(message = "菜单名称不能为空")
    @Size(min = 0, max = 50, message = "菜单名称长度不能超过50个字符")
    private String menuName;
    private String parentId;
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer orderNum;
    @Size(min = 0, max = 200, message = "路由地址不能超过200个字符")
    private String path;
    @Size(min = 0, max = 200, message = "组件路径不能超过200个字符")
    private String component;
    @Size(max = 255, message = "路由参数不能超过255个字符")
    private String query;
    @Size(min = 0, max = 50, message = "路由名称长度不能超过50个字符")
    private String routeName;
    private String isFrame;
    private String isCache;
    @NotBlank(message = "菜单类型不能为空")
    private String menuType;
    private String visible;
    private String status;
    @Size(min = 0, max = 100, message = "权限标识长度不能超过100个字符")
    @Pattern(regexp = "^[a-zA-Z0-9:_|-]*$", message = "权限标识只能包含字母、数字、冒号、下划线和横竖线")
    private String perms;
    @Size(max = 100, message = "菜单图标不能超过100个字符")
    private String icon;
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
