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
public class SysDeptQueryPojo {
    private String deptId;
    private String parentId;
    private String deptName;
    private String status;
    private String filterDeptId;
    private Integer filterOrderNum;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterParentId;
    private String filterAncestors;
    private String filterLeader;
    private String filterPhone;
    private String filterEmail;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private List<String> scopeIds;
    private DataScopePojo scope;
}
