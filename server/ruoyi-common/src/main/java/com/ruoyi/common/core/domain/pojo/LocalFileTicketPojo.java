package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 仅存入 Redis，客户端只接收随机票据。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class LocalFileTicketPojo {
    /** 票据授权访问的本地对象键 */
    private String key;
    /** 签发时约定的文件字节数，未指定时为空 */
    private Long size;
    /** 文件的 MIME 类型 */
    private String contentType;
    /** 读取文件时使用的 Content-Disposition 响应头 */
    private String disposition;
}
