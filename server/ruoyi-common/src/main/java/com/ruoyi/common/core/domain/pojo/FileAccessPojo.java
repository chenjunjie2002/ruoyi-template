package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 服务端根据当前用户、权限和存储配置计算的文件访问条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileAccessPojo {
    /** 存储空间标识，仅由服务端存储实现提供 */
    private String bucketName;
    /** 根据当前账号和原始上传任务信息计算的对象键 */
    private String uploadObjectKey;
    /** 发起访问的用户编号 */
    private String userId;
    /** 是否拥有跨用户的文件管理权限 */
    private boolean manage;
    /** 是否有权查询用户及头像引用 */
    private boolean readUser;
    /** 是否有权查询公告引用 */
    private boolean readNotice;
    /** 仅从服务端 DataScope 切面获取。 */
    private DataScopePojo scope;
}
