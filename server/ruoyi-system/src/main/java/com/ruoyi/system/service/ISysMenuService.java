package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.vo.RouterVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;

import java.util.List;
import java.util.Set;

/**
 * 管理菜单、按钮权限、授权树和用户路由。
 *
 * @author ruoyi
 */
public interface ISysMenuService extends IService<SysMenu> {
    /**
     * 查询指定用户可见的全部菜单节点，管理员可查看所有节点。
     *
     * @param userId 用户编号
     * @return 可见的目录、菜单和按钮
     */
    public List<SysMenu> selectMenuList(String userId);

    /**
     * 按条件过滤菜单，普通用户仅返回已授权的节点。
     *
     * @param menu 菜单筛选条件
     * @param userId 用户编号
     * @return 符合条件且对该用户可见的菜单节点
     */
    public List<SysMenu> selectMenuList(SysMenuQueryPojo menu, String userId);

    /**
     * 读取用户的有效菜单权限并拆分逗号分隔的标识。
     *
     * @param userId 用户编号
     * @return 去重后的菜单权限标识集合
     */
    public Set<String> selectMenuPermsByUserId(String userId);

    /**
     * 批量加载启用的普通角色所获菜单权限，并回填各角色的权限集合。
     *
     * @param roles 待计算权限的角色列表
     * @return 本次加载的全部权限标识并集
     */
    Set<String> selectRolePermissions(List<SysRole> roles);

    /**
     * 以根目录为起点组装用户可访问的已启用菜单树，排除按钮。
     *
     * @param userId 用户编号
     * @return 带子节点的顶层目录和菜单
     */
    public List<SysMenu> selectMenuTreeByUserId(String userId);

    /**
     * 根据角色的菜单勾选策略查询授权树需要回显的节点。
     *
     * @param roleId 角色编号
     * @return 应勾选的菜单编号列表
     */
    public List<String> selectMenuListByRoleId(String roleId);

    /**
     * 将菜单树转换为前端导航路由，跳过表单构建器组件。
     *
     * @param menus 已按层级组装的菜单树
     * @return 含嵌套路由和展示属性的前端路由列表
     */
    public List<RouterVo> buildMenus(List<SysMenu> menus);

    /**
     * 以上级不在输入列表中的菜单为根，按层级挂载子节点。
     *
     * @param menus 平铺的菜单节点
     * @return 菜单树根节点列表，找不到根时返回原列表
     */
    public List<SysMenu> buildMenuTree(List<SysMenu> menus);

    /**
     * 将平铺菜单节点转换为前端树形选择项。
     *
     * @param menus 待组装的菜单列表
     * @return 包含子节点的菜单选项
     */
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus);

    /**
     * 按编号读取菜单配置。
     *
     * @param menuId 菜单编号
     * @return 菜单信息，不存在时返回 null
     */
    public SysMenu selectMenuById(String menuId);

    /**
     * 校验上级节点、同级名称及路由配置后新增菜单。
     *
     * @param menu 待新增的目录、菜单或按钮
     * @return 新增的节点数
     */
    public int insertMenu(SysMenu menu);

    /**
     * 锁定原节点并校验层级和路由，按版本更新菜单，提交后使权限缓存失效。
     *
     * @param menu 带节点编号和原版本号的菜单变更信息
     * @return 更新成功时返回 1
     */
    public int updateMenu(SysMenu menu);

    /**
     * 按原版本号批量更新菜单顺序，任一项未更新时回滚。
     *
     * @param menuIds 待排序的菜单编号
     * @param orderNums 与菜单编号一一对应的目标顺序
     * @param versions 各菜单的原版本号
     */
    public void updateMenuSort(String[] menuIds, String[] orderNums, Integer[] versions);

    /**
     * 锁定并删除无子节点且未被角色引用的菜单。
     *
     * @param menuId 菜单编号
     * @return 实际删除的节点数
     */
    public int deleteMenuById(String menuId);

    /**
     * 批量插入菜单，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysMenu> list);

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
    int updateBatch(List<SysMenu> list);

    /**
     * 批量新增菜单，空值字段使用数据库列的默认值。
     *
     * @param list 非空的菜单列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysMenu> list);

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

    /**
     * 按条件组装用户可见的菜单选择树。
     *
     * @param menu 菜单筛选条件
     * @param userId 用户编号
     * @return 用于菜单选择的树形选项
     */
    List<SysMenuTreeVo> treeOptions(SysMenuQueryPojo menu, String userId);

    /**
     * 为角色授权页组装当前用户可见的菜单树和指定角色的已选节点。
     *
     * @param roleId 待授权的角色编号
     * @param userId 当前操作人的用户编号
     * @return 可见菜单树及应勾选的菜单编号
     */
    SysRoleMenuTreeVo roleTree(String roleId, String userId);

    /**
     * 根据用户授权和启用状态生成前端导航路由。
     *
     * @param userId 用户编号
     * @return 用户可用的路由列表
     */
    List<RouterVo> routers(String userId);
}
