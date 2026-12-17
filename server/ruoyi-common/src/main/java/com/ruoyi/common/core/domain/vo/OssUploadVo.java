package com.ruoyi.common.core.domain.vo;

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
public class OssUploadVo {
    private String host;

    private String url;

    private String key;

    private String probeUrl;

    private String signatureVersion;

    private String credential;

    private String ossDate;

    private String successActionStatus;

    private String contentType;

    private String forbidOverwrite;

    private String objectAcl;

    private String policy;

    private String signature;
}
