package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileAccessPojo {
    /** 仅由当前存储实现提供，不接收客户端输入。 */
    private String bucketName;
    /** 仅用当前账号和上传任务信息在服务端计算。 */
    private String uploadObjectKey;
    private String userId;
    private boolean manage;
    private boolean readUser;
    private boolean readNotice;
    /** 仅从服务端 DataScope 切面获取。 */
    private DataScopePojo scope;
}
