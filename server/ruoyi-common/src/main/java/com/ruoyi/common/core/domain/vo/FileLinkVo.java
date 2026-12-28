package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 指定文件的临时预览或下载凭据。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileLinkVo {
    /**
     * 文件资源编号
     *
     * @required
     * @NotNull
     */
    private String fileId;
    /**
     * 临时访问地址，本地模式需向此地址 POST 读取票据
     *
     * @required
     * @NotNull
     */
    private String url;
    /**
     * 本地文件读取票据，云存储签名地址无需此字段
     *
     * @required
     * @Nullable
     */
    private String ticket;
    /**
     * 访问凭据到期时间，Unix 毫秒时间戳
     *
     * @required
     * @NotNull
     */
    private long expiresAt;
}
