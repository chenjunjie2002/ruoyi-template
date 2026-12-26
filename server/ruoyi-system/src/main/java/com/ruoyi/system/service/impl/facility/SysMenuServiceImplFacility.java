package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import lombok.experimental.UtilityClass;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@UtilityClass
public class SysMenuServiceImplFacility {
    public void checkMenu(SysMenu menu, SysMenu existing, boolean create) {
        String action = create ? "新增" : "修改";
        if (existing != null && (create || !existing.getId().equals(menu.getId()))) {
            throw new ServiceException(action + "菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        if (UserConstants.YES_FRAME.equals(menu.getIsFrame()) && !StringUtils.ishttp(menu.getPath())) {
            throw new ServiceException(action + "菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
    }

    public String routeName(SysMenu menu) {
        return StrUtil.emptyToDefault(menu.getRouteName(), menu.getPath());
    }

    public void checkRouteConfigUnique(SysMenu menu, List<SysMenu> matching, boolean create) {
        for (SysMenu item : matching) {
            if (item.getId().equals(menu.getId())) {
                continue;
            }
            boolean samePath = StrUtil.equalsIgnoreCase(menu.getPath(), item.getPath());
            boolean sameParent = StrUtil.equals(menu.getSysMenuId(), item.getSysMenuId());
            boolean root = UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId());
            if ((samePath && (sameParent || root)) || StrUtil.equalsIgnoreCase(routeName(menu), routeName(item))) {
                String action = create ? "新增" : "修改";
                throw new ServiceException(action + "菜单'" + menu.getMenuName() + "'失败，路由名称或地址已存在");
            }
        }
    }

    public void checkParentCycle(SysMenu menu, List<SysMenu> parents) {
        Map<String, String> hierarchy = parents.stream().collect(Collectors.toMap(SysMenu::getId, SysMenu::getSysMenuId));
        Set<String> visited = new HashSet<>();
        String current = menu.getSysMenuId();
        while (current != null && visited.add(current)) {
            if (current.equals(menu.getId())) {
                throw new ServiceException("修改菜单'" + menu.getMenuName() + "'失败，上级菜单不能选择自己或自己的子菜单");
            }
            current = hierarchy.get(current);
        }
    }

    public void checkNoChild(int children) {
        if (children > 0) {
            throw new ServiceException("存在子菜单,不允许删除", HttpStatus.WARN);
        }
    }

    public void checkNoRole(int roles) {
        if (roles > 0) {
            throw new ServiceException("菜单已分配,不允许删除", HttpStatus.WARN);
        }
    }

    public List<SysMenu> sortChanges(String[] menuIds, String[] orderNums, Integer[] versions) {
        if (ArrayUtil.isEmpty(menuIds) || ArrayUtil.isEmpty(orderNums) || ArrayUtil.isEmpty(versions)
                || menuIds.length != orderNums.length || menuIds.length != versions.length) {
            throw new ServiceException("保存排序异常，请联系管理员");
        }
        List<SysMenu> changes = new ArrayList<>(menuIds.length);
        for (int i = 0; i < menuIds.length; i++) {
            if (StrUtil.isBlank(menuIds[i]) || !NumberUtil.isInteger(orderNums[i])
                    || versions[i] == null || versions[i] < 0) {
                throw new ServiceException("保存排序异常，请联系管理员");
            }
            SysMenu item = new SysMenu();
            item.setId(menuIds[i]);
            item.setOrderNum(Integer.valueOf(orderNums[i]));
            item.setVersion(versions[i]);
            changes.add(item);
        }
        return changes;
    }

    /** 一次按父节点建索引，保留列表中的原始顺序。 */
    public List<SysMenu> attachChildren(List<SysMenu> items, List<SysMenu> roots) {
        Map<String, List<SysMenu>> children = new HashMap<>();
        for (SysMenu item : items) {
            children.computeIfAbsent(item.getSysMenuId(), ignored -> new ArrayList<>()).add(item);
        }
        Deque<SysMenu> queue = new ArrayDeque<>(roots);
        while (!queue.isEmpty()) {
            SysMenu item = queue.removeFirst();
            List<SysMenu> sub = children.remove(item.getId());
            item.setChildren(sub == null ? new ArrayList<>() : sub);
            if (sub != null) {
                queue.addAll(sub);
            }
        }
        return roots;
    }

    /**
     * 获取路由名称
     *
     * @param menu 菜单信息
     * @return 路由名称
     */
    public String getRouteName(SysMenu menu) {
        // 非外链并且是一级目录（类型为目录）
        if (isMenuFrame(menu)) {
            return StringUtils.EMPTY;
        }
        return getRouteName(menu.getRouteName(), menu.getPath());
    }

    /**
     * 获取路由名称，如没有配置路由名称则取路由地址
     *
     * @param name 路由名称
     * @param path 路由地址
     * @return 路由名称（驼峰格式）
     */
    public String getRouteName(String name, String path) {
        String routerName = StringUtils.isNotEmpty(name) ? name : path;
        return StringUtils.capitalize(routerName);
    }

    /**
     * 获取路由地址
     *
     * @param menu 菜单信息
     * @return 路由地址
     */
    public String getRouterPath(SysMenu menu) {
        String routerPath = menu.getPath();
        // 内链打开外网方式
        if (!UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && isInnerLink(menu)) {
            routerPath = innerLinkReplaceEach(routerPath);
        }
        // 非外链并且是一级目录（类型为目录）
        if (UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && UserConstants.TYPE_DIR.equals(menu.getMenuType())
                && UserConstants.NO_FRAME.equals(menu.getIsFrame())) {
            routerPath = "/" + menu.getPath();
        }
        // 非外链并且是一级目录（类型为菜单）
        else if (isMenuFrame(menu)) {
            routerPath = "/";
        }
        return routerPath;
    }

    /**
     * 获取组件信息
     *
     * @param menu 菜单信息
     * @return 组件信息
     */
    public String getComponent(SysMenu menu) {
        String component = UserConstants.LAYOUT;
        if (StringUtils.isNotEmpty(menu.getComponent()) && !isMenuFrame(menu)) {
            component = menu.getComponent();
        } else if (StringUtils.isEmpty(menu.getComponent()) && !UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && isInnerLink(menu)) {
            component = UserConstants.INNER_LINK;
        } else if (StringUtils.isEmpty(menu.getComponent()) && isParentView(menu)) {
            component = UserConstants.PARENT_VIEW;
        }
        return component;
    }

    /**
     * 是否为菜单内部跳转
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public boolean isMenuFrame(SysMenu menu) {
        return UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && UserConstants.TYPE_MENU.equals(menu.getMenuType())
                && UserConstants.NO_FRAME.equals(menu.getIsFrame());
    }

    /**
     * 是否为parent_view组件
     *
     * @param menu 菜单信息
     * @return 结果
     */
    private boolean isParentView(SysMenu menu) {
        return !UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && UserConstants.TYPE_DIR.equals(menu.getMenuType());
    }

    /**
     * 是否为内链组件
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public boolean isInnerLink(SysMenu menu) {
        return UserConstants.NO_FRAME.equals(menu.getIsFrame()) && StringUtils.ishttp(menu.getPath());
    }

    /**
     * 内链域名特殊字符替换
     *
     * @return 替换后的内链域名
     */
    public String innerLinkReplaceEach(String path) {
        return StringUtils.replaceEach(path, new String[]{Constants.HTTP, Constants.HTTPS, Constants.WWW, ".", ":"},
                new String[]{"", "", "", "/", "/"});
    }
}
