package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 角色菜单授权树与已选节点。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleMenuTreeVo {
    /**
     * 角色已选的菜单编号列表
     *
     * @required
     * @NotNull
     */
    private List<String> checkedKeys;
    /**
     * 可选菜单树
     *
     * @required
     * @NotNull
     */
    private List<MenuVo> menus;

    /** 菜单授权树节点。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class MenuVo {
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
         * @NotNull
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
        private List<MenuVo> children;
    }
}
