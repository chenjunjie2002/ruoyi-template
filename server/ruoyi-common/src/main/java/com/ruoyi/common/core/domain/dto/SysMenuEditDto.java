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
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 菜单编号 */
    @NotBlank(message = "菜单编号不能为空")
    private String menuId;
    /** 节点名称 */
    @NotBlank(message = "菜单名称不能为空")
    @Size(min = 0, max = 50, message = "菜单名称长度不能超过50个字符")
    private String menuName;
    /** 上级菜单编号，顶级节点填 0 */
    private String parentId;
    /** 显示顺序，值越小越靠前 */
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer orderNum;
    /** 路由地址，外链须以 http:// 或 https:// 开头 */
    @Size(min = 0, max = 200, message = "路由地址不能超过200个字符")
    private String path;
    /** 前端页面的组件路径 */
    @Size(min = 0, max = 200, message = "组件路径不能超过200个字符")
    private String component;
    /** 路由参数，填写 JSON 对象字符串 */
    @Size(max = 255, message = "路由参数不能超过255个字符")
    private String query;
    /** 路由名称 */
    @Size(min = 0, max = 50, message = "路由名称长度不能超过50个字符")
    private String routeName;
    /**
     * 是否为外链
     *
     * @see com.ruoyi.common.enums.MenuFrame
     */
    private String isFrame;
    /**
     * 页面缓存设置
     *
     * @see com.ruoyi.common.enums.MenuCache
     */
    private String isCache;
    /**
     * 菜单节点类型
     *
     * @see com.ruoyi.common.enums.MenuType
     */
    @NotBlank(message = "菜单类型不能为空")
    private String menuType;
    /**
     * 菜单可见性
     *
     * @see com.ruoyi.common.enums.MenuVisibility
     */
    private String visible;
    /**
     * 菜单状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 菜单或按钮的权限标识 */
    @Size(min = 0, max = 100, message = "权限标识长度不能超过100个字符")
    @Pattern(regexp = "^[a-zA-Z0-9:_|-]*$", message = "权限标识只能包含字母、数字、冒号、下划线和横竖线")
    private String perms;
    /** 菜单图标标识 */
    @Size(max = 100, message = "菜单图标不能超过100个字符")
    private String icon;
    /** 备注 */
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;
}
