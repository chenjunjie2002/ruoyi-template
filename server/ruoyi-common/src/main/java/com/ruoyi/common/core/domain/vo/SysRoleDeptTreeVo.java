package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleDeptTreeVo {
    private List<String> checkedKeys;
    private List<DeptVo> depts;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class DeptVo {
        private String id;
        private String label;
        private boolean disabled;
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        private List<DeptVo> children;
    }
}
