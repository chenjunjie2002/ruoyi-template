package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 待分配角色的用户筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysRoleUnallocatedUserListDto extends BasePageDto {
    private String roleId;
    private String userName;
    private String phonenumber;
    private String status;
    private String filterUserId;
    private String filterNickName;
    private String filterDeptId;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterUserType;
    private String filterEmail;
    private String filterSex;
    private String filterAvatar;
    private String filterPasswordSet;
    private String filterLoginIp;
    private String beginLoginDate;
    private String endLoginDate;
    private String beginPwdUpdateDate;
    private String endPwdUpdateDate;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
    private String beginTime;
    private String endTime;
}
