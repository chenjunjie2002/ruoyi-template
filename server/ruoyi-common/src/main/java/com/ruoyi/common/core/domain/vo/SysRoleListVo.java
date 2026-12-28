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
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
    /**
     * 角色编号
     *
     * @required
     * @NotNull
     */
    private String roleId;
    /**
     * 角色名称
     *
     * @required
     * @NotNull
     */
    private String roleName;
    /**
     * 角色权限字符
     *
     * @required
     * @NotNull
     */
    private String roleKey;
    /**
     * 角色显示顺序，值越小越靠前
     *
     * @required
     * @NotNull
     */
    private Integer roleSort;
    /**
     * 角色数据范围
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.DataScopeType
     */
    private String dataScope;
    /**
     * 菜单树勾选时是否联动父子节点
     *
     * @required
     * @NotNull
     */
    private boolean menuCheckStrictly;
    /**
     * 部门树勾选时是否联动父子节点
     *
     * @required
     * @NotNull
     */
    private boolean deptCheckStrictly;
    /**
     * 角色状态
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /**
     * 是否为内置管理员角色
     *
     * @required
     * @NotNull
     */
    private boolean admin;
    /**
     * 角色选择标记，用户表单已选项以 roleIds 为准
     *
     * @required
     * @NotNull
     */
    private boolean flag;
    /**
     * 创建人账号
     *
     * @required
     * @NotNull
     */
    private String createBy;
    /**
     * 创建时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 最后修改人账号
     *
     * @required
     * @NotNull
     */
    private String updateBy;
    /**
     * 最后修改时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /**
     * 备注
     *
     * @required
     * @Nullable
     */
    private String remark;
}
