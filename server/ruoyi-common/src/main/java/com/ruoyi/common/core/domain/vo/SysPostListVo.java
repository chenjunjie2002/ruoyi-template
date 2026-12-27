package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 岗位列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysPostListVo {
    /** 记录版本号，修改时原样提交 */
    private Integer version;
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
    /** 创建人账号 */
    private String createBy;
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /** 最后修改人账号 */
    private String updateBy;
    /** 最后修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /** 备注 */
    private String remark;
}
