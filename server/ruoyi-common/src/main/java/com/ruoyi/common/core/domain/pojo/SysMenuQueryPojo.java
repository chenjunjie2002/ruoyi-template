package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 列表与导出使用相同的筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysMenuQueryPojo {
    private String menuName;
    private String status;
    private String visible;
    private String filterMenuId;
    private String filterMenuType;
    private Integer filterOrderNum;
    private String filterPerms;
    private String filterComponent;
    private String filterParentId;
    private String filterPath;
    private String filterQuery;
    private String filterRouteName;
    private String filterIsFrame;
    private String filterIsCache;
    private String filterIcon;
    private String filterCreateBy;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
    private String userId;
}
