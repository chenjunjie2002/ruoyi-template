package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDeptDetailVo;
import com.ruoyi.common.core.domain.vo.SysDeptParentVo;
import com.ruoyi.common.core.domain.vo.SysRoleDeptTreeVo;

import java.util.List;

/**
 * 维护部门层级、数据范围和部门选择树。
 *
 * @author ruoyi
 */
public interface ISysDeptService extends IService<SysDept> {
    /**
     * 按筛选条件查询当前数据范围内的部门。
     *
     * @param dept 部门筛选条件
     * @return 用于构建部门树的平铺记录
     */
    public List<SysDept> selectDeptList(SysDeptQueryPojo dept);

    /**
     * 查询当前用户可见的部门并构建选择树。
     *
     * @param dept 部门筛选条件
     * @return 部门选择树的根节点列表
     */
    public List<TreeSelect> selectDeptTreeList(SysDeptQueryPojo dept);

    /**
     * 将上级不在输入列表中的部门作为根节点，逐层挂载下级。
     *
     * @param depts 待组装的部门列表
     * @return 部门树根节点列表，找不到根时返回原列表
     */
    public List<SysDept> buildDeptTree(List<SysDept> depts);

    /**
     * 将平铺部门记录转换为前端树形选择项。
     *
     * @param depts 待组装的部门列表
     * @return 包含子节点的部门选项
     */
    public List<TreeSelect> buildDeptTreeSelect(List<SysDept> depts);

    /**
     * 根据角色的部门勾选策略查询需要回显的部门。
     *
     * @param roleId 角色编号
     * @return 应选中的部门编号列表
     */
    public List<String> selectDeptListByRoleId(String roleId);

    /**
     * 根据编号读取部门资料。
     *
     * @param deptId 部门编号
     * @return 部门资料，不存在时返回 null
     */
    public SysDept selectDeptById(String deptId);

    /**
     * 校验当前用户对指定部门的数据权限，管理员免检。
     *
     * @param deptId 待校验的部门编号
     */
    public void checkDeptDataScope(String deptId);

    /**
     * 校验同级名称、上级权限及状态后生成祖先路径并新增部门。
     *
     * @param dept 填写上级编号的部门资料
     * @return 新增的部门数
     */
    public int insertDept(SysDept dept);

    /**
     * 校验部门层级、启停条件及版本，调整上级时同步更新后代路径。
     *
     * @param dept 带编号和原版本号的部门资料
     * @return 当前部门的更新行数
     */
    public int updateDept(SysDept dept);

    /**
     * 检查数据权限后按版本批量保存部门顺序，任一项未更新时回滚。
     *
     * @param deptIds 待排序的部门编号
     * @param orderNums 与部门编号一一对应的目标顺序
     * @param versions 各部门的原版本号
     */
    public void updateDeptSort(String[] deptIds, String[] orderNums, Integer[] versions);

    /**
     * 校验权限后删除无下级、无用户且未被角色引用的部门。
     *
     * @param deptId 部门编号
     * @return 实际删除的部门数
     */
    public int deleteDeptById(String deptId);

    /**
     * 批量插入部门，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysDept> list);

    /**
     * 按主键批量物理删除部门，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的部门主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新部门，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysDept> list);

    /**
     * 批量新增部门，空值字段使用数据库列的默认值。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysDept> list);

    /**
     * 插入部门，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的部门
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysDept record);

    /**
     * 仅使用有值的字段插入部门，遇到重复键时更新相应字段。
     *
     * @param record 待写入的部门，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysDept record);

    /**
     * 校验数据权限后组装部门编辑详情。
     *
     * @param deptId 部门编号
     * @return 部门编辑资料
     */
    SysDeptDetailVo detail(String deptId);

    /**
     * 筛选可选上级部门，排除本部门和全部后代。
     *
     * @param deptId 当前正在编辑的部门编号
     * @return 可用作上级的部门选项
     */
    List<SysDeptParentVo> parentOptions(String deptId);

    /**
     * 为角色数据权限编辑页组装部门树及已选部门。
     *
     * @param roleId 角色编号
     * @return 可见部门树及应勾选的部门编号
     */
    SysRoleDeptTreeVo roleTree(String roleId);
}
