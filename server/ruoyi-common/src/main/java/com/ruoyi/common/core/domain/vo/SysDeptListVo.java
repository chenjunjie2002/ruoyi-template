package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 部门列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDeptListVo {
    /** 记录版本号，修改时原样提交 */
    private Integer version;
    /** 部门编号 */
    private String deptId;
    /** 上级部门编号，根节点的上级为 0 */
    private String parentId;
    /** 从根到上级的部门编号，以逗号分隔 */
    private String ancestors;
    /** 部门名称 */
    private String deptName;
    /** 显示顺序，值越小越靠前 */
    private Integer orderNum;
    /** 部门负责人 */
    private String leader;
    /** 部门联系电话 */
    private String phone;
    /** 邮箱地址 */
    private String email;
    /**
     * 部门状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 上级部门名称 */
    private String parentName;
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
}
