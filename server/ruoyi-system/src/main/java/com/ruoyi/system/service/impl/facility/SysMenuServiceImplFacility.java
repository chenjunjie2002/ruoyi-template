package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.enums.MenuCache;
import com.ruoyi.common.enums.MenuFrame;
import com.ruoyi.common.enums.MenuType;
import com.ruoyi.common.enums.MenuVisibility;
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

/** 校验菜单层级与路由配置，组装菜单树和前端路由属性。 */
@UtilityClass
public class SysMenuServiceImplFacility {
    /** 用于校验菜单路由参数的 JSON 读取器。 */
    private static final ObjectReader ROUTE_QUERY = new ObjectMapper().readerFor(JsonNode.class)
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    /**
     * 检查路由参数是否为单个 JSON 对象，将空白文本规范为空字符串。
     *
     * @param menu 待保存的菜单配置
     * @throws ServiceException 路由参数不能解析为单个对象
     */
    private void checkQuery(SysMenu menu) {
        String query = menu.getQuery();
        if (query == null) {
            return;
        }
        if (StrUtil.isBlank(query)) {
            menu.setQuery("");
            return;
        }
        try {
            JsonNode value = ROUTE_QUERY.readValue(query);
            if (value != null && value.isObject()) {
                return;
            }
        } catch (JsonProcessingException ignored) {
            // 统一提示，避免将底层解析异常和用户输入回显给界面。
        }
        throw new ServiceException("路由参数须为 JSON 对象", HttpStatus.BAD_REQUEST);
    }

    /**
     * 检查节点类型和路由。仅在新建或切换类型时重置不适用的隐藏字段。
     *
     * @param menu 待保存的菜单，按类型调整配置
     * @param previousType 修改前的节点类型，新增时为 null
     * @throws ServiceException 节点类型、路由地址或参数无效
     */
    public void prepareMenu(SysMenu menu, String previousType) {
        String type = menu.getMenuType();
        boolean button = MenuType.BUTTON.getValue().equals(type);
        boolean directory = MenuType.DIRECTORY.getValue().equals(type);
        if (!button && !directory && !MenuType.MENU.getValue().equals(type)) {
            throw new ServiceException("请选择正确的菜单类型", HttpStatus.BAD_REQUEST);
        }
        if (!button && StrUtil.isBlank(menu.getPath())) {
            throw new ServiceException("路由地址不能为空", HttpStatus.BAD_REQUEST);
        }
        if (MenuType.MENU.getValue().equals(type)) {
            checkQuery(menu);
            return;
        }
        if (type.equals(previousType)) {
            return;
        }
        menu.setComponent("");
        menu.setQuery("");
        menu.setRouteName("");
        menu.setIsCache(MenuCache.CACHE.getValue());
        if (directory) {
            menu.setPerms("");
        } else {
            menu.setPath("");
            menu.setIsFrame(MenuFrame.INTERNAL.getValue());
            menu.setVisible(MenuVisibility.VISIBLE.getValue());
            menu.setIcon(UserConstants.MENU_DEFAULT_ICON);
        }
    }

    /**
     * 校验同级菜单名称和外链地址。
     *
     * @param menu 待保存的菜单
     * @param existing 同级同名记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 名称重复或外链缺少 HTTP 协议
     */
    public void checkMenu(SysMenu menu, SysMenu existing, boolean create) {
        String action = create ? "新增" : "修改";
        if (existing != null && (create || !existing.getId().equals(menu.getId()))) {
            throw new ServiceException(action + "菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        if (!MenuType.BUTTON.getValue().equals(menu.getMenuType()) && MenuFrame.EXTERNAL.getValue().equals(menu.getIsFrame())
                && !StringUtils.ishttp(menu.getPath())) {
            throw new ServiceException(action + "菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
    }

    /**
     * 取得用于唯一性检查的有效路由名称。
     *
     * @param menu 菜单配置
     * @return 配置的名称，未设置时使用路由地址
     */
    public String routeName(SysMenu menu) {
        return StrUtil.emptyToDefault(menu.getRouteName(), menu.getPath());
    }

    /**
     * 忽略大小写校验路由名称及路径冲突，跳过当前记录。
     *
     * @param menu 待保存的菜单
     * @param matching 名称或路径可能冲突的已有节点
     * @param create 是否为新增操作
     * @throws ServiceException 路由名称重复或地址冲突
     */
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

    /**
     * 检查现有下级是否允许节点改型，并沿目标上级路径排除循环引用。
     *
     * @param menu 带新类型和目标上级的菜单
     * @param parents 含编号、上级和类型的菜单节点集合
     * @throws ServiceException 节点改型与下级冲突，或目标上级为自身或其下级
     */
    public void checkHierarchy(SysMenu menu, List<SysMenu> parents) {
        // 路由树只递归目录。已有子路由不能因父级改型而从导航中消失。
        for (SysMenu child : parents) {
            if (!menu.getId().equals(child.getSysMenuId())) {
                continue;
            }
            if (MenuType.BUTTON.getValue().equals(menu.getMenuType())) {
                throw new ServiceException("存在子菜单，不能改为按钮", HttpStatus.BAD_REQUEST);
            }
            if (MenuType.MENU.getValue().equals(menu.getMenuType()) && !MenuType.BUTTON.getValue().equals(child.getMenuType())) {
                throw new ServiceException("请先移走下级目录和菜单", HttpStatus.BAD_REQUEST);
            }
        }
        Map<String, String> hierarchy = parents.stream().collect(Collectors.toMap(SysMenu::getId, SysMenu::getSysMenuId));
        Set<String> visited = new HashSet<String>();
        String current = menu.getSysMenuId();
        while (current != null && visited.add(current)) {
            if (current.equals(menu.getId())) {
                throw new ServiceException("修改菜单'" + menu.getMenuName() + "'失败，上级菜单不能选择自己或自己的子菜单");
            }
            current = hierarchy.get(current);
        }
    }

    /**
     * 确认待删除的菜单没有下级节点。
     *
     * @param children 该菜单的直接子节点数
     * @throws ServiceException 仍有子节点
     */
    public void checkNoChild(int children) {
        if (children > 0) {
            throw new ServiceException("存在子菜单,不允许删除", HttpStatus.WARN);
        }
    }

    /**
     * 删除菜单前核对角色授权。
     *
     * @param roles 关联此菜单的角色数
     * @throws ServiceException 菜单仍分配给角色
     */
    public void checkNoRole(int roles) {
        if (roles > 0) {
            throw new ServiceException("菜单已分配,不允许删除", HttpStatus.WARN);
        }
    }

    /**
     * 按下标配对菜单编号、显示顺序和版本号，组装批量更新记录。
     *
     * @param menuIds 待排序的菜单编号
     * @param orderNums 非负整数形式的显示顺序
     * @param versions 各记录原有的版本号
     * @return 仅包含编号、顺序和版本号的菜单列表
     * @throws ServiceException 数组为空、长度不一致或单项值不合法
     */
    public List<SysMenu> sortChanges(String[] menuIds, String[] orderNums, Integer[] versions) {
        if (ArrayUtil.isEmpty(menuIds) || ArrayUtil.isEmpty(orderNums) || ArrayUtil.isEmpty(versions)
                || menuIds.length != orderNums.length || menuIds.length != versions.length) {
            throw new ServiceException("排序记录、顺序和版本必须一一对应", HttpStatus.BAD_REQUEST);
        }
        List<SysMenu> changes = new ArrayList<SysMenu>(menuIds.length);
        for (int i = 0; i < menuIds.length; i++) {
            if (StrUtil.isBlank(menuIds[i]) || !NumberUtil.isInteger(orderNums[i])
                    || versions[i] == null || versions[i] < 0) {
                throw new ServiceException("请检查排序记录、整数顺序及版本号", HttpStatus.BAD_REQUEST);
            }
            int order = Integer.parseInt(orderNums[i]);
            if (order < 0) {
                throw new ServiceException("显示顺序不能小于0", HttpStatus.BAD_REQUEST);
            }
            SysMenu item = new SysMenu();
            item.setId(menuIds[i]);
            item.setOrderNum(order);
            item.setVersion(versions[i]);
            changes.add(item);
        }
        return changes;
    }

    /**
     * 按父节点编号建立索引，依次挂接下级菜单并保留同级节点的原始顺序。
     *
     * @param items 全部候选菜单节点
     * @param roots 作为树入口的节点
     * @return 已填充子节点的根节点列表
     */
    public List<SysMenu> attachChildren(List<SysMenu> items, List<SysMenu> roots) {
        Map<String, List<SysMenu>> children = new HashMap<String, List<SysMenu>>();
        for (SysMenu item : items) {
            children.computeIfAbsent(item.getSysMenuId(), (String ignored) -> new ArrayList<SysMenu>()).add(item);
        }
        Deque<SysMenu> queue = new ArrayDeque<SysMenu>(roots);
        while (!queue.isEmpty()) {
            SysMenu item = queue.removeFirst();
            List<SysMenu> sub = children.remove(item.getId());
            item.setChildren(sub == null ? new ArrayList<SysMenu>() : sub);
            if (sub != null) {
                queue.addAll(sub);
            }
        }
        return roots;
    }

    /**
     * 生成菜单对应的前端路由名。
     *
     * @param menu 菜单配置
     * @return 一级非外链菜单的外层路由名为空，其他节点返回首字母大写的路由名
     */
    public String getRouteName(SysMenu menu) {
        // 非外链并且是一级目录（类型为目录）
        if (isMenuFrame(menu)) {
            return StringUtils.EMPTY;
        }
        return getRouteName(menu.getRouteName(), menu.getPath());
    }

    /**
     * 选择路由名称并将首字母转为大写。
     *
     * @param name 显式配置的路由名称
     * @param path 未配置名称时使用的路由地址
     * @return 前端识别路由的名称
     */
    public String getRouteName(String name, String path) {
        String routerName = StringUtils.isNotEmpty(name) ? name : path;
        return StringUtils.capitalize(routerName);
    }

    /**
     * 按菜单层级和打开方式生成前端路由路径。
     *
     * @param menu 菜单配置
     * @return 处理了一级目录、一级菜单和内链的路由路径
     */
    public String getRouterPath(SysMenu menu) {
        String routerPath = menu.getPath();
        // 内链打开外网方式
        if (!UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && isInnerLink(menu)) {
            routerPath = innerLinkReplaceEach(routerPath);
        }
        // 非外链并且是一级目录（类型为目录）
        if (UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && MenuType.DIRECTORY.getValue().equals(menu.getMenuType())
                && MenuFrame.INTERNAL.getValue().equals(menu.getIsFrame())) {
            routerPath = "/" + menu.getPath();
        }
        // 非外链并且是一级目录（类型为菜单）
        else if (isMenuFrame(menu)) {
            routerPath = "/";
        }
        return routerPath;
    }

    /**
     * 根据显式配置、层级和链接类型确定路由组件。
     *
     * @param menu 菜单配置
     * @return 页面、布局、内链或父视图组件标识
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
     * 判断是否需要为一级菜单添加外层布局。
     *
     * @param menu 菜单配置
     * @return 一级非外链的菜单节点返回 true
     */
    public boolean isMenuFrame(SysMenu menu) {
        return UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && MenuType.MENU.getValue().equals(menu.getMenuType())
                && MenuFrame.INTERNAL.getValue().equals(menu.getIsFrame());
    }

    /**
     * 判断是否使用父视图承载下级路由。
     *
     * @param menu 菜单配置
     * @return 非顶层目录返回 true
     */
    private boolean isParentView(SysMenu menu) {
        return !UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && MenuType.DIRECTORY.getValue().equals(menu.getMenuType());
    }

    /**
     * 判断是否在系统内嵌入 HTTP 或 HTTPS 链接。
     *
     * @param menu 菜单配置
     * @return 地址为网络链接且按非外链方式打开时返回 true
     */
    public boolean isInnerLink(SysMenu menu) {
        return MenuFrame.INTERNAL.getValue().equals(menu.getIsFrame()) && StringUtils.ishttp(menu.getPath());
    }

    /**
     * 将内链地址转换为路由片段，移除协议和 www 并替换点号、冒号。
     *
     * @param path 内链原始地址
     * @return 转换后的路由片段
     */
    public String innerLinkReplaceEach(String path) {
        return StringUtils.replaceEach(path, new String[]{Constants.HTTP, Constants.HTTPS, Constants.WWW, ".", ":"},
                new String[]{"", "", "", "/", "/"});
    }
}
