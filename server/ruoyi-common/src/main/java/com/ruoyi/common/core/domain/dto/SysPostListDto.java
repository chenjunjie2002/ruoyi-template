package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 岗位列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysPostListDto extends BasePageDto {
    /** 岗位编码关键字 */
    private String postCode;
    /** 岗位名称关键字 */
    private String postName;
    /**
     * 岗位状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 岗位编号 */
    private String filterPostId;
    /** 岗位显示顺序，值越小越靠前 */
    private Integer filterPostSort;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
    /** 备注关键字 */
    private String filterRemark;
}
