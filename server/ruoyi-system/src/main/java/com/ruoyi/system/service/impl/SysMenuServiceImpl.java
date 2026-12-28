package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.converter.SysMenuConverter;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysViewerPermissionPojo;
import com.ruoyi.common.core.domain.vo.MetaVo;
import com.ruoyi.common.core.domain.vo.RouterVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.MenuCache;
import com.ruoyi.common.enums.MenuType;
import com.ruoyi.common.enums.MenuVisibility;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysMenuMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserOnlineService;
import com.ruoyi.system.service.impl.facility.SysMenuServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理菜单、按钮权限、授权树和用户路由。
 *
 * @author ruoyi
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements ISysMenuService {
    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    @Autowired
    private ISysUserOnlineService onlineService;

    /**
     * 查询指定用户可见的全部菜单节点，管理员可查看所有节点。
     *
     * @param userId 用户编号
     * @return 可见的目录、菜单和按钮
     */
    @Override
    public List<SysMenu> selectMenuList(String userId) {
        return selectMenuList(new SysMenuQueryPojo(), userId);
    }

    /**
     * 按条件过滤菜单，普通用户仅返回已授权的节点。
     *
     * @param menu 菜单筛选条件
     * @param userId 用户编号
     * @return 符合条件且对该用户可见的菜单节点
     */
    @Override
    public List<SysMenu> selectMenuList(SysMenuQueryPojo menu, String userId) {
        List<SysMenu> menuList = null;
        // 管理员显示所有菜单信息
        if (SecurityUtils.isAdmin(userId)) {
            menuList = menuMapper.selectMenuList(menu);
        } else {
            menu.setUserId(userId);
            menuList = menuMapper.selectMenuListByUserId(menu);
        }
        return menuList;
    }

    /**
     * 读取用户的有效菜单权限并拆分逗号分隔的标识。
     *
     * @param userId 用户编号
     * @return 去重后的菜单权限标识集合
     */
    @Override
    public Set<String> selectMenuPermsByUserId(String userId) {
        List<String> perms = menuMapper.selectMenuPermsByUserId(userId);
        Set<String> permsSet = new HashSet<String>();
        for (String perm : perms) {
            if (StringUtils.isNotEmpty(perm)) {
                permsSet.addAll(Arrays.asList(perm.trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 批量加载启用的普通角色所获菜单权限，并回填各角色的权限集合。
     *
     * @param roles 待计算权限的角色列表
     * @return 本次加载的全部权限标识并集
     */
    @Override
    public Set<String> selectRolePermissions(List<SysRole> roles) {
        Map<String, Set<String>> grants = new HashMap<String, Set<String>>();
        for (SysRole role : roles) {
            role.setPermissions(new HashSet<String>());
            if (EnableStatus.NORMAL.getValue().equals(role.getStatus()) && !role.isAdmin()) {
                grants.put(role.getId(), role.getPermissions());
            }
        }
        Set<String> permissions = new HashSet<String>();
        if (!grants.isEmpty()) {
            for (SysViewerPermissionPojo row : menuMapper.selectRolePermissions(grants.keySet())) {
                List<String> values = StrUtil.splitTrim(row.getPerms(), ',');
                grants.get(row.getRoleId()).addAll(values);
                permissions.addAll(values);
            }
        }
        return permissions;
    }

    /**
     * 以根目录为起点组装用户可访问的已启用菜单树，排除按钮。
     *
     * @param userId 用户编号
     * @return 带子节点的顶层目录和菜单
     */
    @Override
    public List<SysMenu> selectMenuTreeByUserId(String userId) {
        List<SysMenu> menus = null;
        if (SecurityUtils.isAdmin(userId)) {
            menus = menuMapper.selectMenuTreeAll();
        } else {
            menus = menuMapper.selectMenuTreeByUserId(userId);
        }
        List<SysMenu> roots = menus.stream()
                .filter((SysMenu item) -> UserConstants.MENU_ROOT_ID.equals(item.getSysMenuId())).toList();
        return SysMenuServiceImplFacility.attachChildren(menus, roots);
    }

    /**
     * 根据角色的菜单勾选策略查询授权树需要回显的节点。
     *
     * @param roleId 角色编号
     * @return 应勾选的菜单编号列表
     * @throws ServiceException 角色不可见或已删除
     */
    @Override
    public List<String> selectMenuListByRoleId(String roleId) {
        roleService.checkRoleDataScope(roleId);
        SysRole role = roleService.selectRoleById(roleId);
        if (role == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return menuMapper.selectMenuListByRoleId(roleId, role.getMenuCheckStrictly());
    }

    /**
     * 将菜单树转换为前端导航路由，跳过表单构建器组件。
     *
     * @param menus 已按层级组装的菜单树
     * @return 含嵌套路由和展示属性的前端路由列表
     */
    @Override
    public List<RouterVo> buildMenus(List<SysMenu> menus) {
        List<RouterVo> routers = new LinkedList<RouterVo>();
        for (SysMenu menu : menus) {
            // 仅裁剪下发的导航，不修改数据库中的菜单、授权或业务表单。
            if (StringUtils.startsWith(menu.getComponent(), UserConstants.FORM_BUILDER_COMPONENT)) {
                continue;
            }
            RouterVo router = new RouterVo();
            router.setHidden(MenuVisibility.HIDDEN.getValue().equals(menu.getVisible()));
            router.setName(SysMenuServiceImplFacility.getRouteName(menu));
            router.setPath(SysMenuServiceImplFacility.getRouterPath(menu));
            router.setComponent(SysMenuServiceImplFacility.getComponent(menu));
            router.setQuery(menu.getQuery());
            router.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), MenuCache.NO_CACHE.getValue().equals(menu.getIsCache()),
                    StringUtils.ishttp(menu.getPath()) ? menu.getPath() : null));
            List<SysMenu> cMenus = menu.getChildren();
            if (MenuType.DIRECTORY.getValue().equals(menu.getMenuType()) && (StringUtils.isNotEmpty(cMenus) || UserConstants.TOOL_DIRECTORY.equals(menu.getPath()))) {
                List<RouterVo> children = buildMenus(cMenus);
                if (children.isEmpty()) {
                    continue;
                }
                router.setAlwaysShow(true);
                router.setRedirect(UserConstants.NO_REDIRECT);
                router.setChildren(children);
            } else if (SysMenuServiceImplFacility.isMenuFrame(menu)) {
                router.setMeta(null);
                List<RouterVo> childrenList = new ArrayList<RouterVo>();
                RouterVo children = new RouterVo();
                children.setPath(menu.getPath());
                children.setComponent(menu.getComponent());
                children.setName(SysMenuServiceImplFacility.getRouteName(menu.getRouteName(), menu.getPath()));
                children.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), MenuCache.NO_CACHE.getValue().equals(menu.getIsCache()),
                    StringUtils.ishttp(menu.getPath()) ? menu.getPath() : null));
                children.setQuery(menu.getQuery());
                childrenList.add(children);
                router.setChildren(childrenList);
            } else if (UserConstants.MENU_ROOT_ID.equals(menu.getSysMenuId()) && SysMenuServiceImplFacility.isInnerLink(menu)) {
                router.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon()));
                router.setPath("/");
                List<RouterVo> childrenList = new ArrayList<RouterVo>();
                RouterVo children = new RouterVo();
                String routerPath = SysMenuServiceImplFacility.innerLinkReplaceEach(menu.getPath());
                children.setPath(routerPath);
                children.setComponent(UserConstants.INNER_LINK);
                children.setName(SysMenuServiceImplFacility.getRouteName(menu.getRouteName(), routerPath));
                children.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), menu.getPath()));
                childrenList.add(children);
                router.setChildren(childrenList);
            }
            routers.add(router);
        }
        return routers;
    }

    /**
     * 以上级不在输入列表中的菜单为根，按层级挂载子节点。
     *
     * @param menus 平铺的菜单节点
     * @return 菜单树根节点列表，找不到根时返回原列表
     */
    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        Set<String> ids = menus.stream().map(SysMenu::getId).collect(Collectors.toSet());
        List<SysMenu> roots = menus.stream().filter((SysMenu item) -> !ids.contains(item.getSysMenuId())).toList();
        return roots.isEmpty() ? menus : SysMenuServiceImplFacility.attachChildren(menus, roots);
    }

    /**
     * 将平铺菜单节点转换为前端树形选择项。
     *
     * @param menus 待组装的菜单列表
     * @return 包含子节点的菜单选项
     */
    @Override
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus) {
        List<SysMenu> menuTrees = buildMenuTree(menus);
        return menuTrees.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 按编号读取菜单配置。
     *
     * @param menuId 菜单编号
     * @return 菜单信息，不存在时返回 null
     */
    @Override
    public SysMenu selectMenuById(String menuId) {
        return menuMapper.selectMenuById(menuId);
    }

    /**
     * 校验上级节点、同级名称及路由配置后新增菜单。
     *
     * @param menu 待新增的目录、菜单或按钮
     * @return 新增的节点数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.MENU, objectType = ChangeObjectType.MENU, action = ChangeAction.CREATE,
            idField = SysMenu.Fields.id)
    public int insertMenu(SysMenu menu) {
        SysMenuServiceImplFacility.prepareMenu(menu, null);
        checkMenu(menu, true);
        menu.setId(IdWorker.getIdStr());
        return menuMapper.insertMenu(menu);
    }

    /**
     * 锁定并检查上级节点类型，校验同级名称和非按钮节点的路由唯一性。
     *
     * @param menu 已预处理的菜单配置
     * @param create 是否为新增操作
     */
    private void checkMenu(SysMenu menu, boolean create) {
        String parentId = menu.getSysMenuId();
        if (parentId != null && !UserConstants.MENU_ROOT_ID.equals(parentId)) {
            String parentType = menuMapper.lockMenuType(parentId);
            if (parentType == null) {
                throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
            }
            if (MenuType.BUTTON.getValue().equals(parentType)) {
                throw new ServiceException("按钮不能作为上级菜单", HttpStatus.BAD_REQUEST);
            }
            if (MenuType.MENU.getValue().equals(parentType) && !MenuType.BUTTON.getValue().equals(menu.getMenuType())) {
                throw new ServiceException("菜单下只能添加按钮", HttpStatus.BAD_REQUEST);
            }
        }
        SysMenu existing = menuMapper.checkMenuNameUnique(menu.getMenuName(), parentId);
        SysMenuServiceImplFacility.checkMenu(menu, existing, create);
        if (!MenuType.BUTTON.getValue().equals(menu.getMenuType())) {
            String route = SysMenuServiceImplFacility.routeName(menu);
            List<SysMenu> matching = menuMapper.selectMenusByPathOrRouteName(menu.getPath(), route);
            SysMenuServiceImplFacility.checkRouteConfigUnique(menu, matching, create);
        }
    }

    /**
     * 锁定原节点并校验层级和路由，按版本更新菜单，提交后使权限缓存失效。
     *
     * @param menu 带节点编号和原版本号的菜单变更信息
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.MENU, objectType = ChangeObjectType.MENU, action = ChangeAction.UPDATE,
            idField = SysMenu.Fields.id)
    public int updateMenu(SysMenu menu) {
        String previousType = menuMapper.lockMenuType(menu.getId());
        if (previousType == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SysMenuServiceImplFacility.prepareMenu(menu, previousType);
        checkMenu(menu, false);
        List<SysMenu> parents = lambdaQuery().select(SysMenu::getId, SysMenu::getSysMenuId, SysMenu::getMenuType).list();
        SysMenuServiceImplFacility.checkHierarchy(menu, parents);
        if (menuMapper.updateMenu(menu) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        onlineService.invalidatePermissionsAfterCommit();
        return 1;
    }

    /**
     * 按原版本号批量更新菜单顺序，任一项未更新时回滚。
     *
     * @param menuIds 待排序的菜单编号
     * @param orderNums 与菜单编号一一对应的目标顺序
     * @param versions 各菜单的原版本号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.MENU, objectType = ChangeObjectType.MENU, action = ChangeAction.SORT)
    public void updateMenuSort(String[] menuIds, String[] orderNums, Integer[] versions) {
        List<SysMenu> changes = SysMenuServiceImplFacility.sortChanges(menuIds, orderNums, versions);
        if (menuMapper.updateMenuSort(changes) != changes.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 锁定并删除无子节点且未被角色引用的菜单。
     *
     * @param menuId 菜单编号
     * @return 实际删除的节点数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.MENU, objectType = ChangeObjectType.MENU, action = ChangeAction.DELETE)
    public int deleteMenuById(String menuId) {
        if (menuMapper.lockMenuType(menuId) == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SysMenuServiceImplFacility.checkNoChild(menuMapper.hasChildByMenuId(menuId));
        SysMenuServiceImplFacility.checkNoRole(roleMenuMapper.checkMenuExistRole(menuId));
        return menuMapper.deleteMenuById(menuId);
    }

    /**
     * 批量插入菜单，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysMenu> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除菜单，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的菜单主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新菜单，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysMenu> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增菜单，空值字段使用数据库列的默认值。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysMenu> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入菜单，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的菜单
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysMenu record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入菜单，遇到重复键时更新相应字段。
     *
     * @param record 待写入的菜单，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysMenu record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 按条件组装用户可见的菜单选择树。
     *
     * @param menu 菜单筛选条件
     * @param userId 用户编号
     * @return 用于菜单选择的树形选项
     */
    @Override
    public List<SysMenuTreeVo> treeOptions(SysMenuQueryPojo menu, String userId) {
        return buildMenuTreeSelect(selectMenuList(menu, userId)).stream()
                .map(SysMenuConverter::treeSelectToSysMenuTreeVo).toList();
    }

    /**
     * 为角色授权页组装当前用户可见的菜单树和指定角色的已选节点。
     *
     * @param roleId 待授权的角色编号
     * @param userId 当前操作人的用户编号
     * @return 可见菜单树及应勾选的菜单编号
     */
    @Override
    public SysRoleMenuTreeVo roleTree(String roleId, String userId) {
        return new SysRoleMenuTreeVo()
                .setCheckedKeys(selectMenuListByRoleId(roleId))
                .setMenus(buildMenuTreeSelect(selectMenuList(userId)).stream()
                        .map(SysMenuConverter::treeSelectToSysRoleMenuTreeVoMenuVo).toList());
    }

    /**
     * 根据用户授权和启用状态生成前端导航路由。
     *
     * @param userId 用户编号
     * @return 用户可用的路由列表
     */
    @Override
    public List<RouterVo> routers(String userId) {
        return buildMenus(selectMenuTreeByUserId(userId));
    }
}
