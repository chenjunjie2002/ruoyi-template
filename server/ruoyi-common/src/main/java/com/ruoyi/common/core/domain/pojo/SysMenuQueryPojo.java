package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 菜单查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysMenuQueryPojo {
    /** 节点名称关键字 */
    private String menuName;
    /**
     * 菜单状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /**
     * 菜单可见性
     *
     * @see com.ruoyi.common.enums.MenuVisibility
     */
    private String visible;
    /** 菜单编号 */
    private String filterMenuId;
    /**
     * 菜单节点类型
     *
     * @see com.ruoyi.common.enums.MenuType
     */
    private String filterMenuType;
    /** 显示顺序，值越小越靠前 */
    private Integer filterOrderNum;
    /** 菜单或按钮的权限标识关键字 */
    private String filterPerms;
    /** 前端页面的组件路径关键字 */
    private String filterComponent;
    /** 上级菜单编号，顶级节点填 0 */
    private String filterParentId;
    /** 路由地址关键字 */
    private String filterPath;
    /** 路由参数关键字 */
    private String filterQuery;
    /** 路由名称关键字 */
    private String filterRouteName;
    /**
     * 是否为外链
     *
     * @see com.ruoyi.common.enums.MenuFrame
     */
    private String filterIsFrame;
    /**
     * 页面缓存设置
     *
     * @see com.ruoyi.common.enums.MenuCache
     */
    private String filterIsCache;
    /** 菜单图标标识关键字 */
    private String filterIcon;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
    /** 备注关键字 */
    private String filterRemark;
    /** 服务端用于限制菜单可见范围的当前用户编号 */
    private String userId;
}
