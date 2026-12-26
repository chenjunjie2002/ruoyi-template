package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/**
 * 由服务端登录主体授权，未匹配任何范围时拒绝访问。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class DataScopePojo {
    private boolean unrestricted;
    private List<String> roleIds;
    private String deptId;
    private String subtreeId;
    private String userId;
}
