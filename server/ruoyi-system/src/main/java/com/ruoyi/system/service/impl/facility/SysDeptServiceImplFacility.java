package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@UtilityClass
public class SysDeptServiceImplFacility {
    public void checkDataScope(List<String> deptIds, List<SysDept> visible) {
        Set<String> allowed = visible.stream().map(SysDept::getId).collect(Collectors.toSet());
        if (!allowed.containsAll(deptIds)) {
            throw new ServiceException("没有权限访问部门数据！");
        }
    }

    public void checkNameUnique(SysDept dept, SysDept existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(dept.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "部门'" + dept.getDeptName() + "'失败，部门名称已存在");
        }
    }

    public void checkParentActive(SysDept parent) {
        if (parent == null || !UserConstants.DEPT_NORMAL.equals(parent.getStatus())) {
            throw new ServiceException("部门停用，不允许新增");
        }
    }

    public void checkParent(SysDept dept, SysDept parent) {
        if (dept.getId().equals(dept.getSysDeptId())) {
            throw new ServiceException("修改部门'" + dept.getDeptName() + "'失败，上级部门不能是自己");
        }
        if (parent != null && StrUtil.splitTrim(parent.getAncestors(), ',').contains(dept.getId())) {
            throw new ServiceException("上级部门不能选择自己的下级部门");
        }
    }

    public void checkInactiveChildren(int activeChildren) {
        if (activeChildren > 0) {
            throw new ServiceException("该部门包含未停用的子部门！");
        }
    }

    public void checkNoChild(int children) {
        if (children > 0) {
            throw new ServiceException("存在下级部门,不允许删除", HttpStatus.WARN);
        }
    }

    public void checkNoUser(int users) {
        if (users > 0) {
            throw new ServiceException("部门存在用户,不允许删除", HttpStatus.WARN);
        }
    }

    public void checkNoRole(int roles) {
        if (roles > 0) {
            throw new ServiceException("部门已用于角色数据权限，请先调整对应角色的数据范围", HttpStatus.WARN);
        }
    }

    public List<SysDept> sortChanges(String[] deptIds, String[] orderNums, Integer[] versions) {
        if (ArrayUtil.isEmpty(deptIds) || ArrayUtil.isEmpty(orderNums) || ArrayUtil.isEmpty(versions)
                || deptIds.length != orderNums.length || deptIds.length != versions.length) {
            throw new ServiceException("排序记录、顺序和版本必须一一对应", HttpStatus.BAD_REQUEST);
        }
        List<SysDept> changes = new ArrayList<SysDept>(deptIds.length);
        for (int i = 0; i < deptIds.length; i++) {
            if (StrUtil.isBlank(deptIds[i]) || !NumberUtil.isInteger(orderNums[i])
                    || versions[i] == null || versions[i] < 0) {
                throw new ServiceException("请检查排序记录、整数顺序及版本号", HttpStatus.BAD_REQUEST);
            }
            int order = Integer.parseInt(orderNums[i]);
            if (order < 0) {
                throw new ServiceException("显示顺序不能小于0", HttpStatus.BAD_REQUEST);
            }
            SysDept item = new SysDept();
            item.setId(deptIds[i]);
            item.setOrderNum(order);
            item.setVersion(versions[i]);
            changes.add(item);
        }
        return changes;
    }

    /** 一次按父节点建索引，保留列表中的原始顺序。 */
    public List<SysDept> attachChildren(List<SysDept> items, List<SysDept> roots) {
        Map<String, List<SysDept>> children = new HashMap<String, List<SysDept>>();
        for (SysDept item : items) {
            children.computeIfAbsent(item.getSysDeptId(), (String ignored) -> new ArrayList<SysDept>()).add(item);
        }
        Deque<SysDept> queue = new ArrayDeque<SysDept>(roots);
        while (!queue.isEmpty()) {
            SysDept item = queue.removeFirst();
            List<SysDept> sub = children.remove(item.getId());
            item.setChildren(sub == null ? new ArrayList<SysDept>() : sub);
            if (sub != null) {
                queue.addAll(sub);
            }
        }
        return roots;
    }
}
