package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/**
 * 列表与导出使用相同的筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserQueryPojo {
    private String userId;
    private String deptId;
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
    private String roleId;
    private List<String> scopeIds;
    private DataScopePojo scope;
}
