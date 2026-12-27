package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 岗位选择项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysPostOptionVo {
    /** 岗位编号 */
    private String postId;
    /** 岗位编码 */
    private String postCode;
    /** 岗位名称 */
    private String postName;
    /** 岗位显示顺序，值越小越靠前 */
    private Integer postSort;
    /**
     * 岗位状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 岗位选择标记，用户表单已选项以 postIds 为准 */
    private boolean flag;
}
