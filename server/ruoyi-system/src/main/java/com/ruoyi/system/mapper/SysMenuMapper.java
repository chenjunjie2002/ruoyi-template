package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysViewerPermissionPojo;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 菜单表 数据层
 *
 * @author ruoyi
 */
public interface SysMenuMapper extends BaseMapper<SysMenu> {
    List<String> lockReferences(@Param("ids") List<String> ids);

    /** 更改节点类型和新增子节点必须以同一条有效记录的当前类型为准。 */
    String lockMenuType(@Param("menuId") String menuId);

    /**
     * 查询系统菜单列表
     *
     * @param menu 菜单信息
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuList(SysMenuQueryPojo menu);

    /**
     * 根据用户所有权限
     *
     * @return 权限列表
     */
    public List<String> selectMenuPerms();

    /**
     * 根据用户查询系统菜单列表
     *
     * @param menu 菜单信息
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuListByUserId(SysMenuQueryPojo menu);

    /** 一次读取所有已生效角色的菜单权限，保留权限与角色的对应关系。 */
    List<SysViewerPermissionPojo> selectRolePermissions(@Param("ids") Collection<String> ids);

    /**
     * 根据用户ID查询权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    public List<String> selectMenuPermsByUserId(String userId);

    /**
     * 根据用户ID查询菜单
     *
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuTreeAll();

    /**
     * 根据用户ID查询菜单
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    public List<SysMenu> selectMenuTreeByUserId(String userId);

    /**
     * 根据角色ID查询菜单树信息
     *
     * @param roleId            角色ID
     * @param menuCheckStrictly 菜单树选择项是否关联显示
     * @return 选中菜单列表
     */
    public List<String> selectMenuListByRoleId(@Param("roleId") String roleId, @Param("menuCheckStrictly") boolean menuCheckStrictly);

    /**
     * 根据菜单ID查询信息
     *
     * @param menuId 菜单ID
     * @return 菜单信息
     */
    public SysMenu selectMenuById(String menuId);

    /**
     * 是否存在菜单子节点
     *
     * @param menuId 菜单ID
     * @return 结果
     */
    public int hasChildByMenuId(String menuId);

    /**
     * 新增菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public int insertMenu(SysMenu menu);

    /**
     * 修改菜单信息
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public int updateMenu(SysMenu menu);

    /**
     * 保存菜单排序
     *
     * @param items 菜单排序及版本
     */
    int updateMenuSort(@Param("items") List<SysMenu> items);

    /**
     * 删除菜单管理信息
     *
     * @param menuId 菜单ID
     * @return 结果
     */
    default int deleteMenuById(String menuId) {
        return update(new SysMenu(), Wrappers.<SysMenu>lambdaUpdate()
                .eq(SysMenu::getId, menuId)
                .set(SysMenu::getDelFlag, Constants.DELETED)
                .setIncrBy(SysMenu::getVersion, 1));
    }

    /**
     * 校验菜单名称是否唯一
     *
     * @param menuName 菜单名称
     * @param parentId 父菜单ID
     * @return 结果
     */
    public SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") String parentId);

    /**
     * 根据路由路径或名称查询菜单信息（用于唯一性校验）
     *
     * @param path      路由地址
     * @param routeName 路由名称
     * @return 匹配的菜单列表
     */
    public List<SysMenu> selectMenusByPathOrRouteName(@Param("path") String path, @Param("routeName") String routeName);

    int batchInsertOrUpdate(@Param("list") List<SysMenu> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysMenu> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysMenu> list);

    int insertOnDuplicateUpdate(SysMenu record);

    int insertOnDuplicateUpdateSelective(SysMenu record);
}
