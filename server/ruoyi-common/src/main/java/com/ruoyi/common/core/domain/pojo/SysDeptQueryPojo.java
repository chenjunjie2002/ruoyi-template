package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 部门查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDeptQueryPojo {
    /** 部门编号 */
    private String deptId;
    /** 上级部门编号，根节点的上级为 0 */
    private String parentId;
    /** 部门名称关键字 */
    private String deptName;
    /**
     * 部门状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 精确匹配的部门编号 */
    private String filterDeptId;
    /** 显示顺序，值越小越靠前 */
    private Integer filterOrderNum;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 上级部门编号，根节点的上级为 0 */
    private String filterParentId;
    /** 祖级部门路径关键字 */
    private String filterAncestors;
    /** 部门负责人关键字 */
    private String filterLeader;
    /** 部门联系电话关键字 */
    private String filterPhone;
    /** 邮箱地址关键字 */
    private String filterEmail;
    /** 创建人账号关键字 */
    private String filterCreateBy;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
    /** 服务端批量校验数据权限时限定的记录编号 */
    private List<String> scopeIds;
    /** 服务端按当前用户权限计算的数据范围 */
    private DataScopePojo scope;
}
