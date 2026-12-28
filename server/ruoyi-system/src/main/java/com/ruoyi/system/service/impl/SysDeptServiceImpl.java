package com.ruoyi.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.converter.SysDeptConverter;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDeptDetailVo;
import com.ruoyi.common.core.domain.vo.SysDeptParentVo;
import com.ruoyi.common.core.domain.vo.SysRoleDeptTreeVo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysDeptMapper;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.impl.facility.SysDeptServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 维护部门层级、数据范围和部门选择树。
 *
 * @author ruoyi
 */
@Service
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements ISysDeptService {
    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private SysRoleDeptMapper roleDeptMapper;

    /**
     * 按筛选条件查询当前数据范围内的部门。
     *
     * @param dept 部门筛选条件
     * @return 用于构建部门树的平铺记录
     */
    @Override
    @DataScope
    public List<SysDept> selectDeptList(SysDeptQueryPojo dept) {
        return deptMapper.selectDeptList(dept);
    }

    /**
     * 查询当前用户可见的部门并构建选择树。
     *
     * @param dept 部门筛选条件
     * @return 部门选择树的根节点列表
     */
    @Override
    public List<TreeSelect> selectDeptTreeList(SysDeptQueryPojo dept) {
        List<SysDept> depts = SpringUtils.getAopProxy(this).selectDeptList(dept);
        return buildDeptTreeSelect(depts);
    }

    /**
     * 将上级不在输入列表中的部门作为根节点，逐层挂载下级。
     *
     * @param depts 待组装的部门列表
     * @return 部门树根节点列表，找不到根时返回原列表
     */
    @Override
    public List<SysDept> buildDeptTree(List<SysDept> depts) {
        Set<String> ids = depts.stream().map(SysDept::getId).collect(Collectors.toSet());
        List<SysDept> roots = depts.stream().filter((SysDept item) -> !ids.contains(item.getSysDeptId())).toList();
        return roots.isEmpty() ? depts : SysDeptServiceImplFacility.attachChildren(depts, roots);
    }

    /**
     * 将平铺部门记录转换为前端树形选择项。
     *
     * @param depts 待组装的部门列表
     * @return 包含子节点的部门选项
     */
    @Override
    public List<TreeSelect> buildDeptTreeSelect(List<SysDept> depts) {
        List<SysDept> deptTrees = buildDeptTree(depts);
        return deptTrees.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 根据角色的部门勾选策略查询需要回显的部门。
     *
     * @param roleId 角色编号
     * @return 应选中的部门编号列表
     * @throws ServiceException 角色不可见或已删除
     */
    @Override
    public List<String> selectDeptListByRoleId(String roleId) {
        roleService.checkRoleDataScope(roleId);
        SysRole role = roleService.selectRoleById(roleId);
        if (role == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return deptMapper.selectDeptListByRoleId(roleId, role.getDeptCheckStrictly());
    }

    /**
     * 根据编号读取部门资料。
     *
     * @param deptId 部门编号
     * @return 部门资料，不存在时返回 null
     */
    @Override
    public SysDept selectDeptById(String deptId) {
        return deptMapper.selectDeptById(deptId);
    }

    /**
     * 校验当前用户对指定部门的数据权限，管理员免检。
     *
     * @param deptId 待校验的部门编号
     */
    @Override
    public void checkDeptDataScope(String deptId) {
        checkDepartments(deptId);
    }

    /**
     * 批量核对部门是否全部可见，忽略空编号和保持原部门的标记。
     *
     * @param deptIds 待校验的部门编号
     */
    private void checkDepartments(String... deptIds) {
        if (SecurityUtils.isAdmin() || ArrayUtil.isEmpty(deptIds)) {
            return;
        }
        List<String> ids = Arrays.stream(deptIds)
                .filter((String id) -> id != null && !UserConstants.KEEP_DEPT_ID.equals(id)).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        SysDeptQueryPojo query = new SysDeptQueryPojo().setScopeIds(ids);
        List<SysDept> visible = SpringUtils.getAopProxy(this).selectDeptList(query);
        SysDeptServiceImplFacility.checkDataScope(ids, visible);
    }

    /**
     * 校验同级名称、上级权限及状态后生成祖先路径并新增部门。
     *
     * @param dept 填写上级编号的部门资料
     * @return 新增的部门数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.DEPT, objectType = ChangeObjectType.DEPT, action = ChangeAction.CREATE,
            idField = SysDept.Fields.id)
    public int insertDept(SysDept dept) {
        SysDept existing = deptMapper.checkDeptNameUnique(dept.getDeptName(), dept.getSysDeptId());
        SysDeptServiceImplFacility.checkNameUnique(dept, existing, true);
        checkDeptDataScope(dept.getSysDeptId());
        SysDept parent = lockParent(dept.getSysDeptId());
        SysDeptServiceImplFacility.checkParentActive(parent);
        dept.setAncestors(parent.getAncestors() + "," + dept.getSysDeptId());
        dept.setId(IdWorker.getIdStr());
        return deptMapper.insertDept(dept);
    }

    /**
     * 锁定待引用的上级部门，防止保存时层级发生变化。
     *
     * @param parentId 目标上级部门编号
     * @return 锁定的上级部门，未指定或保持原归属时返回 null
     */
    private SysDept lockParent(String parentId) {
        if (parentId == null || UserConstants.KEEP_DEPT_ID.equals(parentId)) {
            return null;
        }
        List<SysDept> parents = deptMapper.lockReferences(List.of(parentId));
        if (parents.isEmpty()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return parents.getFirst();
    }

    /**
     * 校验部门层级、启停条件及版本，调整上级时同步更新后代路径。
     *
     * @param dept 带编号和原版本号的部门资料
     * @return 当前部门的更新行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.DEPT, objectType = ChangeObjectType.DEPT, action = ChangeAction.UPDATE,
            idField = SysDept.Fields.id)
    public int updateDept(SysDept dept) {
        checkDepartments(dept.getId(), dept.getSysDeptId());
        SysDept existing = deptMapper.checkDeptNameUnique(dept.getDeptName(), dept.getSysDeptId());
        SysDeptServiceImplFacility.checkNameUnique(dept, existing, false);
        SysDept newParentDept = lockParent(dept.getSysDeptId());
        SysDeptServiceImplFacility.checkParent(dept, newParentDept);
        if (EnableStatus.DISABLED.getValue().equals(dept.getStatus())) {
            SysDeptServiceImplFacility.checkInactiveChildren(deptMapper.selectNormalChildrenDeptById(dept.getId()));
        }
        SysDept oldDept = deptMapper.selectDeptById(dept.getId());
        if (StringUtils.isNotNull(newParentDept) && StringUtils.isNotNull(oldDept)) {
            String newAncestors = newParentDept.getAncestors() + "," + newParentDept.getId();
            String oldAncestors = oldDept.getAncestors();
            dept.setAncestors(newAncestors);
            if (!newAncestors.equals(oldAncestors)) {
                updateDeptChildren(dept.getId(), newAncestors, oldAncestors);
            }
        }
        int result = deptMapper.updateDept(dept);
        if (result != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        if (EnableStatus.NORMAL.getValue().equals(dept.getStatus()) && StringUtils.isNotEmpty(dept.getAncestors())
                && !UserConstants.KEEP_DEPT_ID.equals(dept.getAncestors())) {
            // 如果该部门是启用状态，则启用该部门的所有上级部门
            updateParentDeptStatusNormal(dept);
        }
        return result;
    }

    /**
     * 将部门祖先路径中的上级部门批量设为启用。
     *
     * @param dept 带祖先路径的部门
     */
    private void updateParentDeptStatusNormal(SysDept dept) {
        String ancestors = dept.getAncestors();
        String[] deptIds = Convert.toStrArray(ancestors);
        deptMapper.updateDeptStatusNormal(deptIds, SecurityUtils.getUsername());
    }

    /**
     * 替换后代部门祖先路径中的旧前缀并批量保存。
     *
     * @param deptId 调整上级的部门编号
     * @param newAncestors 调整后的祖先路径
     * @param oldAncestors 调整前的祖先路径
     */
    public void updateDeptChildren(String deptId, String newAncestors, String oldAncestors) {
        List<SysDept> children = deptMapper.selectChildrenDeptById(deptId);
        for (SysDept child : children) {
            child.setAncestors(child.getAncestors().replaceFirst(oldAncestors, newAncestors));
        }
        if (!children.isEmpty() && deptMapper.updateDeptChildren(children) != children.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 检查数据权限后按版本批量保存部门顺序，任一项未更新时回滚。
     *
     * @param deptIds 待排序的部门编号
     * @param orderNums 与部门编号一一对应的目标顺序
     * @param versions 各部门的原版本号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.DEPT, objectType = ChangeObjectType.DEPT, action = ChangeAction.SORT)
    public void updateDeptSort(String[] deptIds, String[] orderNums, Integer[] versions) {
        List<SysDept> changes = SysDeptServiceImplFacility.sortChanges(deptIds, orderNums, versions);
        checkDepartments(deptIds);
        if (deptMapper.updateDeptSort(changes) != changes.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 校验权限后删除无下级、无用户且未被角色引用的部门。
     *
     * @param deptId 部门编号
     * @return 实际删除的部门数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.DEPT, objectType = ChangeObjectType.DEPT, action = ChangeAction.DELETE)
    public int deleteDeptById(String deptId) {
        SysDeptServiceImplFacility.checkNoChild(deptMapper.hasChildByDeptId(deptId));
        SysDeptServiceImplFacility.checkNoUser(deptMapper.checkDeptExistUser(deptId));
        SysDeptServiceImplFacility.checkNoRole(roleDeptMapper.selectCountRoleDeptByDeptId(deptId));
        checkDeptDataScope(deptId);
        return deptMapper.deleteDeptById(deptId);
    }

    /**
     * 批量插入部门，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysDept> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除部门，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的部门主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新部门，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysDept> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增部门，空值字段使用数据库列的默认值。
     *
     * @param list 非空的部门列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDept> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入部门，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的部门
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysDept record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入部门，遇到重复键时更新相应字段。
     *
     * @param record 待写入的部门，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysDept record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 校验数据权限后组装部门编辑详情。
     *
     * @param deptId 部门编号
     * @return 部门编辑资料
     */
    @Override
    public SysDeptDetailVo detail(String deptId) {
        checkDeptDataScope(deptId);
        return SysDeptConverter.sysDeptToSysDeptDetailVo(selectDeptById(deptId));
    }

    /**
     * 筛选可选上级部门，排除本部门和全部后代。
     *
     * @param deptId 当前正在编辑的部门编号
     * @return 可用作上级的部门选项
     */
    @Override
    public List<SysDeptParentVo> parentOptions(String deptId) {
        return SpringUtils.getAopProxy(this).selectDeptList(new SysDeptQueryPojo()).stream()
                .filter((SysDept dept) -> !deptId.equals(dept.getId()) && !StrUtil.split(dept.getAncestors(), ',').contains(deptId))
                .map(SysDeptConverter::sysDeptToSysDeptParentVo).toList();
    }

    /**
     * 为角色数据权限编辑页组装部门树及已选部门。
     *
     * @param roleId 角色编号
     * @return 可见部门树及应勾选的部门编号
     */
    @Override
    public SysRoleDeptTreeVo roleTree(String roleId) {
        return new SysRoleDeptTreeVo()
                .setCheckedKeys(selectDeptListByRoleId(roleId))
                .setDepts(selectDeptTreeList(new SysDeptQueryPojo()).stream()
                        .map(SysDeptConverter::treeSelectToSysRoleDeptTreeVoDeptVo).toList());
    }
}
