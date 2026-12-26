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
public class SysRoleQueryPojo {
    private String roleId;
    private String roleName;
    private String roleKey;
    private String status;
    private String beginTime;
    private String endTime;
    private String filterRoleId;
    private Integer filterRoleSort;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterDataScope;
    private String filterMenuCheckStrictly;
    private String filterDeptCheckStrictly;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
    private List<String> scopeIds;
    private DataScopePojo scope;
}
