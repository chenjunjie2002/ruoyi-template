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
        Set<String> allowed = visible.stream().map(SysDept::getDeptId).collect(Collectors.toSet());
        if (!allowed.containsAll(deptIds)) {
            throw new ServiceException("没有权限访问部门数据！");
        }
    }

    public void checkNameUnique(SysDept dept, SysDept existing, boolean create) {
        if (existing != null && (create || !existing.getDeptId().equals(dept.getDeptId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "部门'" + dept.getDeptName() + "'失败，部门名称已存在");
        }
    }

    public void checkParentActive(SysDept parent) {
        if (parent == null || !UserConstants.DEPT_NORMAL.equals(parent.getStatus())) {
            throw new ServiceException("部门停用，不允许新增");
        }
    }

    public void checkParent(SysDept dept) {
        if (dept.getDeptId().equals(dept.getParentId())) {
            throw new ServiceException("修改部门'" + dept.getDeptName() + "'失败，上级部门不能是自己");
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

    public List<SysDept> sortChanges(String[] deptIds, String[] orderNums) {
        if (ArrayUtil.isEmpty(deptIds) || ArrayUtil.isEmpty(orderNums) || deptIds.length != orderNums.length) {
            throw new ServiceException("保存排序异常，请联系管理员");
        }
        List<SysDept> changes = new ArrayList<>(deptIds.length);
        for (int i = 0; i < deptIds.length; i++) {
            if (StrUtil.isBlank(deptIds[i]) || !NumberUtil.isInteger(orderNums[i])) {
                throw new ServiceException("保存排序异常，请联系管理员");
            }
            SysDept item = new SysDept();
            item.setDeptId(deptIds[i]);
            item.setOrderNum(Integer.valueOf(orderNums[i]));
            changes.add(item);
        }
        return changes;
    }

    /** 一次按父节点建索引，保留列表中的原始顺序。 */
    public List<SysDept> attachChildren(List<SysDept> items, List<SysDept> roots) {
        Map<String, List<SysDept>> children = new HashMap<>();
        for (SysDept item : items) {
            children.computeIfAbsent(item.getParentId(), ignored -> new ArrayList<>()).add(item);
        }
        Deque<SysDept> queue = new ArrayDeque<>(roots);
        while (!queue.isEmpty()) {
            SysDept item = queue.removeFirst();
            List<SysDept> sub = children.remove(item.getDeptId());
            item.setChildren(sub == null ? new ArrayList<>() : sub);
            if (sub != null) {
                queue.addAll(sub);
            }
        }
        return roots;
    }
}
