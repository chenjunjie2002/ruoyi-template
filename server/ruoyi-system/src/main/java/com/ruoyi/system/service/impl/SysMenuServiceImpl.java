package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.converter.SysMenuConverter;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.vo.MetaVo;
import com.ruoyi.common.core.domain.vo.RouterVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysMenuMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.impl.facility.SysMenuServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 菜单 业务层处理
 *
 * @author ruoyi
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements ISysMenuService {
    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    /**
     * 根据用户查询系统菜单列表
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    @Override
    public List<SysMenu> selectMenuList(String userId) {
        return selectMenuList(new SysMenu(), userId);
    }

    /**
     * 查询系统菜单列表
     *
     * @param menu 菜单信息
     * @return 菜单列表
     */
    @Override
    public List<SysMenu> selectMenuList(SysMenu menu, String userId) {
        List<SysMenu> menuList = null;
        // 管理员显示所有菜单信息
        if (SecurityUtils.isAdmin(userId)) {
            menuList = menuMapper.selectMenuList(menu);
        } else {
            menu.getParams().put("userId", userId);
            menuList = menuMapper.selectMenuListByUserId(menu);
        }
        return menuList;
    }

    /**
     * 根据用户ID查询权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectMenuPermsByUserId(String userId) {
        List<String> perms = menuMapper.selectMenuPermsByUserId(userId);
        Set<String> permsSet = new HashSet<>();
        for (String perm : perms) {
            if (StringUtils.isNotEmpty(perm)) {
                permsSet.addAll(Arrays.asList(perm.trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 根据角色ID查询权限
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectMenuPermsByRoleId(String roleId) {
        List<String> perms = menuMapper.selectMenuPermsByRoleId(roleId);
        Set<String> permsSet = new HashSet<>();
        for (String perm : perms) {
            if (StringUtils.isNotEmpty(perm)) {
                permsSet.addAll(Arrays.asList(perm.trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 根据用户ID查询菜单
     *
     * @param userId 用户名称
     * @return 菜单列表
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
                .filter(item -> UserConstants.MENU_ROOT_ID.equals(item.getParentId())).toList();
        return SysMenuServiceImplFacility.attachChildren(menus, roots);
    }

    /**
     * 根据角色ID查询菜单树信息
     *
     * @param roleId 角色ID
     * @return 选中菜单列表
     */
    @Override
    public List<String> selectMenuListByRoleId(String roleId) {
        SysRole role = roleMapper.selectRoleById(roleId);
        return menuMapper.selectMenuListByRoleId(roleId, role.isMenuCheckStrictly());
    }

    /**
     * 构建前端路由所需要的菜单
     *
     * @param menus 菜单列表
     * @return 路由列表
     */
    @Override
    public List<RouterVo> buildMenus(List<SysMenu> menus) {
        List<RouterVo> routers = new LinkedList<RouterVo>();
        for (SysMenu menu : menus) {
            // 仅裁剪下发的导航，不修改数据库中的菜单、授权或业务表单。
            if (StringUtils.startsWithAny(menu.getComponent(), UserConstants.CODE_GENERATOR_COMPONENT, UserConstants.FORM_BUILDER_COMPONENT)) {
                continue;
            }
            RouterVo router = new RouterVo();
            router.setHidden(UserConstants.MENU_HIDDEN.equals(menu.getVisible()));
            router.setName(SysMenuServiceImplFacility.getRouteName(menu));
            router.setPath(SysMenuServiceImplFacility.getRouterPath(menu));
            router.setComponent(SysMenuServiceImplFacility.getComponent(menu));
            router.setQuery(menu.getQuery());
            router.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), UserConstants.NO_CACHE.equals(menu.getIsCache()),
                    StringUtils.ishttp(menu.getPath()) ? menu.getPath() : null));
            List<SysMenu> cMenus = menu.getChildren();
            if (UserConstants.TYPE_DIR.equals(menu.getMenuType()) && (StringUtils.isNotEmpty(cMenus) || UserConstants.TOOL_DIRECTORY.equals(menu.getPath()))) {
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
                children.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), UserConstants.NO_CACHE.equals(menu.getIsCache()),
                    StringUtils.ishttp(menu.getPath()) ? menu.getPath() : null));
                children.setQuery(menu.getQuery());
                childrenList.add(children);
                router.setChildren(childrenList);
            } else if (UserConstants.MENU_ROOT_ID.equals(menu.getParentId()) && SysMenuServiceImplFacility.isInnerLink(menu)) {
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
     * 构建前端所需要树结构
     *
     * @param menus 菜单列表
     * @return 树结构列表
     */
    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        Set<String> ids = menus.stream().map(SysMenu::getMenuId).collect(Collectors.toSet());
        List<SysMenu> roots = menus.stream().filter(item -> !ids.contains(item.getParentId())).toList();
        return roots.isEmpty() ? menus : SysMenuServiceImplFacility.attachChildren(menus, roots);
    }

    /**
     * 构建前端所需要下拉树结构
     *
     * @param menus 菜单列表
     * @return 下拉树结构列表
     */
    @Override
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus) {
        List<SysMenu> menuTrees = buildMenuTree(menus);
        return menuTrees.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 根据菜单ID查询信息
     *
     * @param menuId 菜单ID
     * @return 菜单信息
     */
    @Override
    public SysMenu selectMenuById(String menuId) {
        return menuMapper.selectMenuById(menuId);
    }

    /**
     * 新增保存菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = MENU, action = CREATE, idField = SysMenu.Fields.menuId)
    public int insertMenu(SysMenu menu) {
        SysMenu existing = menuMapper.checkMenuNameUnique(menu.getMenuName(), menu.getParentId());
        SysMenuServiceImplFacility.checkMenu(menu, existing, true);
        String route = SysMenuServiceImplFacility.routeName(menu);
        List<SysMenu> matching = menuMapper.selectMenusByPathOrRouteName(menu.getPath(), route);
        SysMenuServiceImplFacility.checkRouteConfigUnique(menu, matching, true);
        menu.setMenuId(IdWorker.getIdStr());
        return menuMapper.insertMenu(menu);
    }

    /**
     * 修改保存菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = MENU, action = UPDATE, idField = SysMenu.Fields.menuId)
    public int updateMenu(SysMenu menu) {
        SysMenu existing = menuMapper.checkMenuNameUnique(menu.getMenuName(), menu.getParentId());
        SysMenuServiceImplFacility.checkMenu(menu, existing, false);
        List<SysMenu> parents = lambdaQuery().select(SysMenu::getMenuId, SysMenu::getParentId).list();
        SysMenuServiceImplFacility.checkParentCycle(menu, parents);
        String route = SysMenuServiceImplFacility.routeName(menu);
        List<SysMenu> matching = menuMapper.selectMenusByPathOrRouteName(menu.getPath(), route);
        SysMenuServiceImplFacility.checkRouteConfigUnique(menu, matching, false);
        return menuMapper.updateMenu(menu);
    }

    /**
     * 保存菜单排序
     *
     * @param menuIds   菜单ID
     * @param orderNums 排序ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = MENU, action = SORT)
    public void updateMenuSort(String[] menuIds, String[] orderNums) {
        List<SysMenu> changes = SysMenuServiceImplFacility.sortChanges(menuIds, orderNums);
        updateBatchById(changes);
    }

    /**
     * 删除菜单管理信息
     *
     * @param menuId 菜单ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = MENU, action = DELETE)
    public int deleteMenuById(String menuId) {
        SysMenuServiceImplFacility.checkNoChild(menuMapper.hasChildByMenuId(menuId));
        SysMenuServiceImplFacility.checkNoRole(roleMenuMapper.checkMenuExistRole(menuId));
        return menuMapper.deleteMenuById(menuId);
    }

    @Override
    public int batchInsertOrUpdate(List<SysMenu> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysMenu> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysMenu> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysMenu record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysMenu record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public List<SysMenuTreeVo> treeOptions(SysMenu menu, String userId) {
        return buildMenuTreeSelect(selectMenuList(menu, userId)).stream()
                .map(SysMenuConverter::treeSelectToSysMenuTreeVo).toList();
    }

    @Override
    public SysRoleMenuTreeVo roleTree(String roleId, String userId) {
        return new SysRoleMenuTreeVo()
                .setCheckedKeys(selectMenuListByRoleId(roleId))
                .setMenus(buildMenuTreeSelect(selectMenuList(userId)).stream()
                        .map(SysMenuConverter::treeSelectToSysRoleMenuTreeVoMenuVo).toList());
    }

    @Override
    public List<RouterVo> routers(String userId) {
        return buildMenus(selectMenuTreeByUserId(userId));
    }
}
