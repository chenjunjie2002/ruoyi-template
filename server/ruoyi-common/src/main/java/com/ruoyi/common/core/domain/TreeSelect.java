package com.ruoyi.common.core.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.utils.StringUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 部门和菜单共用的递归树选项。
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
public class TreeSelect implements Serializable {
    /** Java 序列化版本标识 */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 节点ID
     */
    private String id;

    /**
     * 节点名称
     */
    private String label;

    /** 为 true 时仅可回显，不能勾选 */
    private boolean disabled = false;

    /** 递归子节点，空列表不参与序列化 */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<TreeSelect> children;

    /**
     * 将部门及其下级递归转换为树选项，停用的部门标记为禁选。
     *
     * @param dept 已组装下级节点的部门
     */
    public TreeSelect(SysDept dept) {
        this.id = dept.getId();
        this.label = dept.getDeptName();
        this.disabled = StringUtils.equals(EnableStatus.DISABLED.getValue(), dept.getStatus());
        this.children = dept.getChildren().stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    /**
     * 将菜单及其子菜单递归转换为树选项。
     *
     * @param menu 已组装子节点的菜单
     */
    public TreeSelect(SysMenu menu) {
        this.id = menu.getId();
        this.label = menu.getMenuName();
        this.children = menu.getChildren().stream().map(TreeSelect::new).collect(Collectors.toList());
    }
}
