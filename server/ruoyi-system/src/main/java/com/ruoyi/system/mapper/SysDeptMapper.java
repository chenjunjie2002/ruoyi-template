package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.enums.DeleteFlag;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 按权限查询部门及其层级，维护祖先路径、启停状态和排序。
 *
 * @author ruoyi
 */
public interface SysDeptMapper extends BaseMapper<SysDept> {
    /**
     * 按主键顺序锁定未删除的部门，供核对引用和层级关系。
     *
     * @param ids 待锁定的部门编号列表
     * @return 部门编号、祖先路径和状态等校验信息
     */
    List<SysDept> lockReferences(@Param("ids") List<String> ids);

    /**
     * 按查询条件和数据范围读取未删除的部门。
     *
     * @param dept 部门筛选条件及数据权限
     * @return 供构建部门树使用的平铺记录
     */
    public List<SysDept> selectDeptList(SysDeptQueryPojo dept);

    /**
     * 查询角色数据权限中需要回显的部门编号。
     *
     * @param roleId 角色编号
     * @param deptCheckStrictly 为 true 时排除已有选中子节点的父节点
     * @return 供部门树勾选的编号列表
     */
    public List<String> selectDeptListByRoleId(@Param("roleId") String roleId, @Param("deptCheckStrictly") boolean deptCheckStrictly);

    /**
     * 按编号查询未删除的部门。
     *
     * @param deptId 部门编号
     * @return 部门信息，不存在时返回 null
     */
    public SysDept selectDeptById(String deptId);

    /**
     * 根据祖先路径查找部门的全部后代。
     *
     * @param deptId 祖先部门编号
     * @return 未删除的后代部门，包含间接下级
     */
    public List<SysDept> selectChildrenDeptById(String deptId);

    /**
     * 统计指定部门下所有已启用的后代部门。
     *
     * @param deptId 祖先部门编号
     * @return 已启用的后代部门数
     */
    public int selectNormalChildrenDeptById(String deptId);

    /**
     * 统计未删除的直接下级部门。
     *
     * @param deptId 上级部门编号
     * @return 直接下级部门数
     */
    public int hasChildByDeptId(String deptId);

    /**
     * 统计直接归属指定部门的未删除用户。
     *
     * @param deptId 部门编号
     * @return 部门内的用户数
     */
    public int checkDeptExistUser(String deptId);

    /**
     * 查找同一上级下占用指定名称的部门。
     *
     * @param deptName 待校验的部门名称
     * @param parentId 上级部门编号
     * @return 同名部门，不存在时返回 null
     */
    public SysDept checkDeptNameUnique(@Param("deptName") String deptName, @Param("parentId") String parentId);

    /**
     * 新增部门并保存上级和祖先路径。
     *
     * @param dept 待新增的部门记录
     * @return 新增的部门数
     */
    public int insertDept(SysDept dept);

    /**
     * 按编号和版本号更新部门资料并递增版本号。
     *
     * @param dept 携带原版本号的部门变更信息
     * @return 更新的部门数，版本冲突时为零
     */
    public int updateDept(SysDept dept);

    /**
     * 批量启用指定部门，供启用下级时同步恢复上级。
     *
     * @param deptIds 需要启用的部门编号
     * @param operator 执行操作的用户名
     */
    public void updateDeptStatusNormal(@Param("deptIds") String[] deptIds, @Param("operator") String operator);

    /**
     * 批量改写后代部门的祖先路径并递增版本号。
     *
     * @param depts 包含部门编号和新祖先路径的记录
     * @return 实际更新的部门数
     */
    public int updateDeptChildren(@Param("depts") List<SysDept> depts);

    /**
     * 按编号和版本号批量更新部门显示顺序。
     *
     * @param items 包含部门编号、原版本号和目标顺序的记录
     * @return 实际更新的部门数
     */
    int updateDeptSort(@Param("items") List<SysDept> items);

    /**
     * 按编号逻辑删除部门。
     *
     * @param deptId 部门编号
     * @return 实际删除的部门数
     */
    default int deleteDeptById(String deptId) {
        return update(new SysDept(), Wrappers.<SysDept>lambdaUpdate()
                .eq(SysDept::getId, deptId)
                .set(SysDept::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysDept::getVersion, 1));
    }

    /**
     * 批量插入部门，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysDept> list);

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
    int updateBatch(@Param("list") List<SysDept> list);

    /**
     * 批量新增部门，空值字段使用数据库列的默认值。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysDept> list);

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
}
