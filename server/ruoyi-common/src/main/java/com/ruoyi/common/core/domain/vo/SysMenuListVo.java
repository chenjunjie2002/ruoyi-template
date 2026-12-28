package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 菜单列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysMenuListVo {
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
    /**
     * 菜单编号
     *
     * @required
     * @NotNull
     */
    private String menuId;
    /**
     * 节点名称
     *
     * @required
     * @NotNull
     */
    private String menuName;
    /**
     * 上级菜单名称
     *
     * @required
     * @Nullable
     */
    private String parentName;
    /**
     * 上级菜单编号，顶级节点填 0
     *
     * @required
     * @Nullable
     */
    private String parentId;
    /**
     * 显示顺序，值越小越靠前
     *
     * @required
     * @Nullable
     */
    private Integer orderNum;
    /**
     * 路由地址，外链须以 http:// 或 https:// 开头
     *
     * @required
     * @Nullable
     */
    private String path;
    /**
     * 前端页面的组件路径
     *
     * @required
     * @Nullable
     */
    private String component;
    /**
     * 路由参数，填写 JSON 对象字符串
     *
     * @required
     * @Nullable
     */
    private String query;
    /**
     * 路由名称
     *
     * @required
     * @Nullable
     */
    private String routeName;
    /**
     * 是否为外链
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.MenuFrame
     */
    private String isFrame;
    /**
     * 页面缓存设置
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.MenuCache
     */
    private String isCache;
    /**
     * 菜单节点类型
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.MenuType
     */
    private String menuType;
    /**
     * 菜单可见性
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.MenuVisibility
     */
    private String visible;
    /**
     * 菜单状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /**
     * 菜单或按钮的权限标识
     *
     * @required
     * @NotNull
     */
    private String perms;
    /**
     * 菜单图标标识
     *
     * @required
     * @Nullable
     */
    private String icon;
    /**
     * 创建人账号
     *
     * @required
     * @NotNull
     */
    private String createBy;
    /**
     * 创建时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 最后修改人账号
     *
     * @required
     * @NotNull
     */
    private String updateBy;
    /**
     * 最后修改时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /**
     * 备注
     *
     * @required
     * @Nullable
     */
    private String remark;
}
