package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 由服务端登录主体授权，未匹配任何范围时拒绝访问。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class DataScopePojo {
    /** 是否有权访问全部数据 */
    private boolean unrestricted;
    /** 授予自定义部门范围的角色编号列表 */
    private List<String> roleIds;
    /** 仅允许查看的部门编号 */
    private String deptId;
    /** 允许查看该部门和下级部门的根编号 */
    private String subtreeId;
    /** 仅允许查看本人数据时的用户编号 */
    private String userId;
}
