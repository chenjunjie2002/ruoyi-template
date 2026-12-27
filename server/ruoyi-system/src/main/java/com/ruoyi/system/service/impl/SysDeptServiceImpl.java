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
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysDeptMapper;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.impl.facility.SysDeptServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 部门管理 服务实现
 *
 * @author ruoyi
 */
@Service
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements ISysDeptService {
    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysRoleDeptMapper roleDeptMapper;

    /**
     * 查询部门管理数据
     *
     * @param dept 部门信息
     * @return 部门信息集合
     */
    @Override
    @DataScope
    public List<SysDept> selectDeptList(SysDeptQueryPojo dept) {
        return deptMapper.selectDeptList(dept);
    }

    /**
     * 查询部门树结构信息
     *
     * @param dept 部门信息
     * @return 部门树信息集合
     */
    @Override
    public List<TreeSelect> selectDeptTreeList(SysDeptQueryPojo dept) {
        List<SysDept> depts = SpringUtils.getAopProxy(this).selectDeptList(dept);
        return buildDeptTreeSelect(depts);
    }

    /**
     * 构建前端所需要树结构
     *
     * @param depts 部门列表
     * @return 树结构列表
     */
    @Override
    public List<SysDept> buildDeptTree(List<SysDept> depts) {
        Set<String> ids = depts.stream().map(SysDept::getId).collect(Collectors.toSet());
        List<SysDept> roots = depts.stream().filter((SysDept item) -> !ids.contains(item.getSysDeptId())).toList();
        return roots.isEmpty() ? depts : SysDeptServiceImplFacility.attachChildren(depts, roots);
    }

    /**
     * 构建前端所需要下拉树结构
     *
     * @param depts 部门列表
     * @return 下拉树结构列表
     */
    @Override
    public List<TreeSelect> buildDeptTreeSelect(List<SysDept> depts) {
        List<SysDept> deptTrees = buildDeptTree(depts);
        return deptTrees.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 根据角色ID查询部门树信息
     *
     * @param roleId 角色ID
     * @return 选中部门列表
     */
    @Override
    public List<String> selectDeptListByRoleId(String roleId) {
        SysRole role = roleMapper.selectRoleById(roleId);
        return deptMapper.selectDeptListByRoleId(roleId, role.getDeptCheckStrictly());
    }

    /**
     * 根据部门ID查询信息
     *
     * @param deptId 部门ID
     * @return 部门信息
     */
    @Override
    public SysDept selectDeptById(String deptId) {
        return deptMapper.selectDeptById(deptId);
    }

    /**
     * 校验部门是否有数据权限
     *
     * @param deptId 部门id
     */
    @Override
    public void checkDeptDataScope(String deptId) {
        checkDepartments(deptId);
    }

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
     * 新增保存部门信息
     *
     * @param dept 部门信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DEPT, action = CREATE, idField = SysDept.Fields.id)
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
     * 修改保存部门信息
     *
     * @param dept 部门信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DEPT, action = UPDATE, idField = SysDept.Fields.id)
    public int updateDept(SysDept dept) {
        checkDepartments(dept.getId(), dept.getSysDeptId());
        SysDept existing = deptMapper.checkDeptNameUnique(dept.getDeptName(), dept.getSysDeptId());
        SysDeptServiceImplFacility.checkNameUnique(dept, existing, false);
        SysDept newParentDept = lockParent(dept.getSysDeptId());
        SysDeptServiceImplFacility.checkParent(dept, newParentDept);
        if (UserConstants.DEPT_DISABLE.equals(dept.getStatus())) {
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
        if (UserConstants.DEPT_NORMAL.equals(dept.getStatus()) && StringUtils.isNotEmpty(dept.getAncestors())
                && !UserConstants.KEEP_DEPT_ID.equals(dept.getAncestors())) {
            // 如果该部门是启用状态，则启用该部门的所有上级部门
            updateParentDeptStatusNormal(dept);
        }
        return result;
    }

    /**
     * 修改该部门的父级部门状态
     *
     * @param dept 当前部门
     */
    private void updateParentDeptStatusNormal(SysDept dept) {
        String ancestors = dept.getAncestors();
        String[] deptIds = Convert.toStrArray(ancestors);
        deptMapper.updateDeptStatusNormal(deptIds, SecurityUtils.getUsername());
    }

    /**
     * 修改子元素关系
     *
     * @param deptId       被修改的部门ID
     * @param newAncestors 新的父ID集合
     * @param oldAncestors 旧的父ID集合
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
     * 保存部门排序
     *
     * @param deptIds   部门ID数组
     * @param orderNums 排序值
     * @param versions  列表中各部门的版本，顺序与 ID 一致
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DEPT, action = SORT)
    public void updateDeptSort(String[] deptIds, String[] orderNums, Integer[] versions) {
        List<SysDept> changes = SysDeptServiceImplFacility.sortChanges(deptIds, orderNums, versions);
        checkDepartments(deptIds);
        if (deptMapper.updateDeptSort(changes) != changes.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 删除部门管理信息
     *
     * @param deptId 部门ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DEPT, action = DELETE)
    public int deleteDeptById(String deptId) {
        SysDeptServiceImplFacility.checkNoChild(deptMapper.hasChildByDeptId(deptId));
        SysDeptServiceImplFacility.checkNoUser(deptMapper.checkDeptExistUser(deptId));
        SysDeptServiceImplFacility.checkNoRole(roleDeptMapper.selectCountRoleDeptByDeptId(deptId));
        checkDeptDataScope(deptId);
        return deptMapper.deleteDeptById(deptId);
    }

    @Override
    public int batchInsertOrUpdate(List<SysDept> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysDept> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDept> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysDept record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysDept record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public SysDeptDetailVo detail(String deptId) {
        checkDeptDataScope(deptId);
        return SysDeptConverter.sysDeptToSysDeptDetailVo(selectDeptById(deptId));
    }

    @Override
    public List<SysDeptParentVo> parentOptions(String deptId) {
        return SpringUtils.getAopProxy(this).selectDeptList(new SysDeptQueryPojo()).stream()
                .filter((SysDept dept) -> !deptId.equals(dept.getId()) && !StrUtil.split(dept.getAncestors(), ',').contains(deptId))
                .map(SysDeptConverter::sysDeptToSysDeptParentVo).toList();
    }

    @Override
    public SysRoleDeptTreeVo roleTree(String roleId) {
        return new SysRoleDeptTreeVo()
                .setCheckedKeys(selectDeptListByRoleId(roleId))
                .setDepts(selectDeptTreeList(new SysDeptQueryPojo()).stream()
                        .map(SysDeptConverter::treeSelectToSysRoleDeptTreeVoDeptVo).toList());
    }
}
