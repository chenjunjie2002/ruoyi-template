package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysViewerPermissionPojo;
import com.ruoyi.common.enums.DeleteFlag;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 查询菜单、角色权限和路由节点，维护菜单层级及排序。
 *
 * @author ruoyi
 */
public interface SysMenuMapper extends BaseMapper<SysMenu> {
    /**
     * 按主键顺序锁定未删除的菜单，供建立关联前核对。
     *
     * @param ids 待引用的菜单编号列表
     * @return 实际锁定的菜单编号
     */
    List<String> lockReferences(@Param("ids") List<String> ids);

    /**
     * 锁定菜单并读取当前节点类型，供修改类型或新增子节点时校验。
     *
     * @param menuId 菜单编号
     * @return 锁定的节点类型，菜单不存在时返回 null
     */
    String lockMenuType(@Param("menuId") String menuId);

    /**
     * 按条件查询未删除的目录、菜单和按钮。
     *
     * @param menu 菜单筛选条件
     * @return 匹配的菜单节点列表
     */
    public List<SysMenu> selectMenuList(SysMenuQueryPojo menu);

    /**
     * 读取所有未删除菜单的权限标识。
     *
     * @return 去重的原始权限标识列表
     */
    public List<String> selectMenuPerms();

    /**
     * 查询已授权给指定用户且符合条件的菜单节点。
     *
     * @param menu 包含用户编号的菜单筛选条件
     * @return 用户获授权的菜单节点列表
     */
    public List<SysMenu> selectMenuListByUserId(SysMenuQueryPojo menu);

    /**
     * 批量读取各启用角色的菜单权限，保留角色与权限的对应关系。
     *
     * @param ids 已生效的角色编号集合
     * @return 角色编号及对应的权限标识
     */
    List<SysViewerPermissionPojo> selectRolePermissions(@Param("ids") Collection<String> ids);

    /**
     * 读取用户通过启用角色获得的有效菜单权限标识。
     *
     * @param userId 用户编号
     * @return 去重的原始权限标识列表
     */
    public List<String> selectMenuPermsByUserId(String userId);

    /**
     * 查询所有已启用的目录和菜单，排除按钮。
     *
     * @return 供生成路由树的平铺节点
     */
    public List<SysMenu> selectMenuTreeAll();

    /**
     * 查询用户获授权的已启用目录和菜单，排除按钮。
     *
     * @param userId 用户编号
     * @return 供生成用户路由树的平铺节点
     */
    public List<SysMenu> selectMenuTreeByUserId(String userId);

    /**
     * 查询角色授权树中需要回显的菜单编号。
     *
     * @param roleId 角色编号
     * @param menuCheckStrictly 为 true 时排除已有选中子节点的父节点
     * @return 供菜单树勾选的编号列表
     */
    public List<String> selectMenuListByRoleId(@Param("roleId") String roleId, @Param("menuCheckStrictly") boolean menuCheckStrictly);

    /**
     * 按编号查询未删除的菜单节点。
     *
     * @param menuId 菜单编号
     * @return 菜单信息，不存在时返回 null
     */
    public SysMenu selectMenuById(String menuId);

    /**
     * 统计菜单下未删除的直接子节点。
     *
     * @param menuId 上级菜单编号
     * @return 直接子节点数
     */
    public int hasChildByMenuId(String menuId);

    /**
     * 新增目录、菜单或按钮节点。
     *
     * @param menu 待新增的菜单信息
     * @return 新增的菜单数
     */
    public int insertMenu(SysMenu menu);

    /**
     * 按编号和版本号更新菜单配置并递增版本号。
     *
     * @param menu 携带原版本号的菜单变更信息
     * @return 更新的菜单数，版本冲突时为零
     */
    public int updateMenu(SysMenu menu);

    /**
     * 按编号和版本号批量更新菜单显示顺序。
     *
     * @param items 包含菜单编号、原版本号和目标顺序的记录
     * @return 实际更新的菜单数
     */
    int updateMenuSort(@Param("items") List<SysMenu> items);

    /**
     * 按编号逻辑删除菜单节点。
     *
     * @param menuId 菜单编号
     * @return 实际删除的菜单数
     */
    default int deleteMenuById(String menuId) {
        return update(new SysMenu(), Wrappers.<SysMenu>lambdaUpdate()
                .eq(SysMenu::getId, menuId)
                .set(SysMenu::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysMenu::getVersion, 1));
    }

    /**
     * 查找同一上级下占用指定名称的菜单。
     *
     * @param menuName 待校验的菜单名称
     * @param parentId 上级菜单编号
     * @return 同名菜单，不存在时返回 null
     */
    public SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") String parentId);

    /**
     * 交叉匹配目录和菜单的路径、路由名称，查找可能冲突的节点。
     *
     * @param path 待校验的路由路径
     * @param routeName 待校验的路由名称
     * @return 路径或名称命中的目录和菜单
     */
    public List<SysMenu> selectMenusByPathOrRouteName(@Param("path") String path, @Param("routeName") String routeName);

    /**
     * 批量插入菜单，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysMenu> list);

    /**
     * 按主键批量物理删除菜单，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的菜单主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新菜单，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysMenu> list);

    /**
     * 批量新增菜单，空值字段使用数据库列的默认值。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysMenu> list);

    /**
     * 插入菜单，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的菜单
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysMenu record);

    /**
     * 仅使用有值的字段插入菜单，遇到重复键时更新相应字段。
     *
     * @param record 待写入的菜单，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysMenu record);
}
