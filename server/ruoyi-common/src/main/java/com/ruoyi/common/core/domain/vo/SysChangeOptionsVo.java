package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 当前账号查询变更记录时可用的筛选项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysChangeOptionsVo {
    /**
     * 有权查看的发起功能选项
     *
     * @required
     * @NotNull
     */
    private List<Option> sources;
    /**
     * 变更动作选项
     *
     * @required
     * @NotNull
     */
    private List<Option> actions;
    /**
     * 可筛选的变更字段选项
     *
     * @required
     * @NotNull
     */
    private List<Option> fields;
    /**
     * 有权查看的业务对象类型选项
     *
     * @required
     * @NotNull
     */
    private List<Option> objects;

    /** 变更记录筛选项。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Option {
        /**
         * 查询时提交的选项值
         *
         * @required
         * @NotNull
         */
        private String value;
        /**
         * 选项的显示名称
         *
         * @required
         * @NotNull
         */
        private String label;
    }
}
