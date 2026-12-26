package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 变更日志查询时角色与菜单权限的关联。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysViewerPermissionPojo {
    private String roleId;
    private String perms;
}
