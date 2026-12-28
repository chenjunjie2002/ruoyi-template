package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.enums.EnableStatus;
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

/** 校验部门权限和层级关系，组装部门树及批量排序数据。 */
@UtilityClass
public class SysDeptServiceImplFacility {
    /**
     * 检查请求中的全部部门编号是否在可见范围内。
     *
     * @param deptIds 待检查的部门编号集合
     * @param visible 应用数据范围后的部门查询结果
     * @throws ServiceException 至少一个编号不存在或不可见
     */
    public void checkDataScope(List<String> deptIds, List<SysDept> visible) {
        Set<String> allowed = visible.stream().map(SysDept::getId).collect(Collectors.toSet());
        if (!allowed.containsAll(deptIds)) {
            throw new ServiceException("没有权限访问部门数据！");
        }
    }

    /**
     * 检查部门名称是否已被其他记录使用，修改时排除自身。
     *
     * @param dept 待保存的部门
     * @param existing 查询到的同名记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 部门名称已被占用
     */
    public void checkNameUnique(SysDept dept, SysDept existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(dept.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "部门'" + dept.getDeptName() + "'失败，部门名称已存在");
        }
    }

    /**
     * 新增部门前校验上级部门存在且启用。
     *
     * @param parent 上级部门查询结果
     * @throws ServiceException 上级部门不存在或已停用
     */
    public void checkParentActive(SysDept parent) {
        if (parent == null || !EnableStatus.NORMAL.getValue().equals(parent.getStatus())) {
            throw new ServiceException("部门停用，不允许新增");
        }
    }

    /**
     * 校验上级部门，避免形成循环层级。
     *
     * @param dept 带目标上级编号的待修改部门
     * @param parent 目标上级及其祖级路径，根层可为空
     * @throws ServiceException 将当前部门或其下级选为上级
     */
    public void checkParent(SysDept dept, SysDept parent) {
        if (dept.getId().equals(dept.getSysDeptId())) {
            throw new ServiceException("修改部门'" + dept.getDeptName() + "'失败，上级部门不能是自己");
        }
        if (parent != null && StrUtil.splitTrim(parent.getAncestors(), ',').contains(dept.getId())) {
            throw new ServiceException("上级部门不能选择自己的下级部门");
        }
    }

    /**
     * 停用部门前检查下级部门状态。
     *
     * @param activeChildren 处于正常状态的下级部门数
     * @throws ServiceException 仍有启用的下级部门
     */
    public void checkInactiveChildren(int activeChildren) {
        if (activeChildren > 0) {
            throw new ServiceException("该部门包含未停用的子部门！");
        }
    }

    /**
     * 确认待删除的部门没有下级节点。
     *
     * @param children 该部门的直接子节点数
     * @throws ServiceException 仍有子节点
     */
    public void checkNoChild(int children) {
        if (children > 0) {
            throw new ServiceException("存在下级部门,不允许删除", HttpStatus.WARN);
        }
    }

    /**
     * 删除部门前检查所属用户。
     *
     * @param users 该部门的用户数
     * @throws ServiceException 部门下仍有用户
     */
    public void checkNoUser(int users) {
        if (users > 0) {
            throw new ServiceException("部门存在用户,不允许删除", HttpStatus.WARN);
        }
    }

    /**
     * 删除部门前检查角色数据权限中的引用。
     *
     * @param roles 引用此部门的角色关联数
     * @throws ServiceException 部门仍用于角色数据权限
     */
    public void checkNoRole(int roles) {
        if (roles > 0) {
            throw new ServiceException("部门已用于角色数据权限，请先调整对应角色的数据范围", HttpStatus.WARN);
        }
    }

    /**
     * 按下标配对部门编号、显示顺序和版本号，组装批量更新记录。
     *
     * @param deptIds 待排序的部门编号
     * @param orderNums 非负整数形式的显示顺序
     * @param versions 各记录原有的版本号
     * @return 仅包含编号、顺序和版本号的部门列表
     * @throws ServiceException 数组为空、长度不一致或单项值不合法
     */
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

    /**
     * 按父节点编号建立索引，依次挂接下级部门并保留同级节点的原始顺序。
     *
     * @param items 全部候选部门节点
     * @param roots 作为树入口的节点
     * @return 已填充子节点的根节点列表
     */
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
