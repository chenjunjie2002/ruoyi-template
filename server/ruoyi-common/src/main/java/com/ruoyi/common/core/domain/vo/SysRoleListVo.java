package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 角色列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleListVo {
    /** 记录版本号，修改时原样提交 */
    private Integer version;
    /** 角色编号 */
    private String roleId;
    /** 角色名称 */
    private String roleName;
    /** 角色权限字符 */
    private String roleKey;
    /** 角色显示顺序，值越小越靠前 */
    private Integer roleSort;
    /**
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    private String dataScope;
    /** 菜单树勾选时是否联动父子节点 */
    private boolean menuCheckStrictly;
    /** 部门树勾选时是否联动父子节点 */
    private boolean deptCheckStrictly;
    /**
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 是否为内置管理员角色 */
    private boolean admin;
    /** 角色选择标记，用户表单已选项以 roleIds 为准 */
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
