package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * 菜单权限表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_menu`")
public class SysMenu extends BaseEntity {
    /**
     * 菜单ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "菜单ID最大长度要小于 32")
    private String id;

    /**
     * 菜单名称
     */
    @TableField(value = "`menu_name`")
    @Size(max = 50, message = "菜单名称最大长度要小于 50")
    @NotBlank(message = "菜单名称不能为空")
    private String menuName;

    /**
     * 父菜单ID，关联 sys_menu.id
     */
    @TableField(value = "`sys_menu_id`")
    @Size(max = 32, message = "父菜单ID，关联 sys_menu.id最大长度要小于 32")
    private String sysMenuId;

    /**
     * 显示顺序
     */
    @TableField(value = "`order_num`")
    private Integer orderNum;

    /**
     * 路由地址
     */
    @TableField(value = "`path`")
    @Size(max = 200, message = "路由地址最大长度要小于 200")
    private String path;

    /**
     * 组件路径
     */
    @TableField(value = "`component`")
    @Size(max = 255, message = "组件路径最大长度要小于 255")
    private String component;

    /**
     * 路由参数
     */
    @TableField(value = "`query`")
    @Size(max = 255, message = "路由参数最大长度要小于 255")
    private String query;

    /**
     * 路由名称
     */
    @TableField(value = "`route_name`")
    @Size(max = 50, message = "路由名称最大长度要小于 50")
    private String routeName;

    /**
     * 是否为外链
     *
     * @see com.ruoyi.common.enums.MenuFrame
     */
    @TableField(value = "`is_frame`")
    private String isFrame;

    /**
     * 页面缓存设置
     *
     * @see com.ruoyi.common.enums.MenuCache
     */
    @TableField(value = "`is_cache`")
    private String isCache;

    /**
     * 菜单节点类型
     *
     * @see com.ruoyi.common.enums.MenuType
     */
    @TableField(value = "`menu_type`")
    @Size(max = 1, message = "菜单类型（M目录 C菜单 F按钮）最大长度要小于 1")
    private String menuType;

    /**
     * 菜单可见性
     *
     * @see com.ruoyi.common.enums.MenuVisibility
     */
    @TableField(value = "`visible`")
    @Size(max = 1, message = "菜单状态（0显示 1隐藏）最大长度要小于 1")
    private String visible;

    /**
     * 菜单状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "菜单状态（0正常 1停用）最大长度要小于 1")
    private String status;

    /**
     * 权限标识
     */
    @TableField(value = "`perms`")
    @Size(max = 100, message = "权限标识最大长度要小于 100")
    private String perms;

    /**
     * 菜单图标
     */
    @TableField(value = "`icon`")
    @Size(max = 100, message = "菜单图标最大长度要小于 100")
    private String icon;

    /** 上级菜单名称 */
    @TableField(exist = false)
    private String parentName;

    /** 当前菜单的直接子节点 */
    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<SysMenu>();

    /** 菜单编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 菜单名称对应的数据库列名 */
    public static final String COL_MENU_NAME = "menu_name";
    /** 父菜单编号对应的数据库列名 */
    public static final String COL_SYS_MENU_ID = "sys_menu_id";
    /** 显示顺序对应的数据库列名 */
    public static final String COL_ORDER_NUM = "order_num";
    /** 路由地址对应的数据库列名 */
    public static final String COL_PATH = "path";
    /** 组件路径对应的数据库列名 */
    public static final String COL_COMPONENT = "component";
    /** 路由参数对应的数据库列名 */
    public static final String COL_QUERY = "query";
    /** 路由名称对应的数据库列名 */
    public static final String COL_ROUTE_NAME = "route_name";
    /** 是否为外链对应的数据库列名 */
    public static final String COL_IS_FRAME = "is_frame";
    /** 是否缓存对应的数据库列名 */
    public static final String COL_IS_CACHE = "is_cache";
    /** 菜单类型对应的数据库列名 */
    public static final String COL_MENU_TYPE = "menu_type";
    /** 菜单状态对应的数据库列名 */
    public static final String COL_VISIBLE = "visible";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 权限标识对应的数据库列名 */
    public static final String COL_PERMS = "perms";
    /** 菜单图标对应的数据库列名 */
    public static final String COL_ICON = "icon";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
}