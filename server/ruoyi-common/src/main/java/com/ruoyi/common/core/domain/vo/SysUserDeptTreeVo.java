package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 用户管理部门树的递归节点。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserDeptTreeVo {
    /**
     * 树节点编号
     *
     * @required
     * @NotNull
     */
    private String id;
    /**
     * 节点显示名称
     *
     * @required
     * @Nullable
     */
    private String label;
    /**
     * 是否禁止选择此节点
     *
     * @required
     * @NotNull
     */
    private boolean disabled;
    /**
     * 子节点列表，叶节点省略此字段
     *
     * @NotNull
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<SysUserDeptTreeVo> children;
}
