package com.ruoyi.framework.web.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ListObjectsV2Request;
import com.aliyun.oss.model.ListObjectsV2Result;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PolicyConditions;
import com.aliyun.oss.model.ResponseHeaderOverrides;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.properties.OssProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "oss", matchIfMissing = true)
public class OssFileStorage implements IFileStorage {
    private final OssProperties config;
    private final OSS client;

    public OssFileStorage(OssProperties config, @Lazy OSS client) {
        this.config = config;
        this.client = client;
    }

    @Override
    public boolean isConfigured() {
        return config.isConfigured();
    }

    @Override
    public String getBucket() {
        return config.getBucket();
    }

    @Override
    public String getResourceHost() {
        return config.getResourceHost();
    }

    @Override
    public String getUploadHost() {
        return config.getUploadHost();
    }

    @Override
    public FileUploadVo signUpload(String key, String contentType, Long size, boolean probe) {
        FileUploadVo form = new FileUploadVo().setHost(getUploadHost()).setSuccessActionStatus(HttpStatus.SUCCESS);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Date expires = Date.from(now.plusSeconds(Constants.FILE_POLICY_SECONDS));
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(now);
        String credential = config.getAccessKeyId() + "/" + timestamp.substring(0, 8) + "/" + config.getRegion()
                + "/oss/aliyun_v4_request";
        form.field("key", key).field("x-oss-signature-version", "OSS4-HMAC-SHA256")
                .field("x-oss-credential", credential).field("x-oss-date", timestamp)
                .field("success_action_status", String.valueOf(form.getSuccessActionStatus()))
                .field("x-oss-content-type", contentType).field("x-oss-forbid-overwrite", "true");
        if (key.startsWith(FileConstants.RESOURCE_PREFIX)) {
            form.field("x-oss-object-acl", CannedAccessControlList.Private.toString());
        }
        PolicyConditions conditions = new PolicyConditions();
        conditions.addConditionItem("bucket", getBucket());
        conditions.addConditionItem(PolicyConditions.COND_CONTENT_LENGTH_RANGE, size == null ? 1 : size,
                size == null ? Constants.FILE_MAX_BYTES : size);
        for (FileUploadVo.FormField field : form.getFields()) {
            // OSS 表单的 x-oss-content-type 对应 policy 中的 content-type。
            String name = "x-oss-content-type".equals(field.getName()) ? "content-type" : field.getName();
            conditions.addConditionItem(name, field.getValue());
        }
        try {
            if (probe) {
                GeneratePresignedUrlRequest head = new GeneratePresignedUrlRequest(getBucket(), key, HttpMethod.HEAD);
                head.setExpiration(expires);
                form.setProbeUrl(client.generatePresignedUrl(head).toExternalForm());
            }
            String policy = client.generatePostPolicy(expires, conditions);
            return form.field("policy", Base64.encode(policy))
                    .field("x-oss-signature", client.calculatePostSignature(policy, Date.from(now)));
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("OSS 上传签名失败", ex);
        }
    }

    @Override
    public FilePagePojo list(String prefix, String continuation, int limit) {
        ListObjectsV2Request request = new ListObjectsV2Request(getBucket(), prefix);
        request.setMaxKeys(limit);
        if (StrUtil.isNotBlank(continuation)) request.setContinuationToken(continuation);
        try {
            ListObjectsV2Result result = client.listObjectsV2(request);
            List<FilePagePojo.Entry> entries = result.getObjectSummaries().stream().map((OSSObjectSummary item) -> new FilePagePojo.Entry(
                    item.getKey(), item.getSize(), item.getLastModified().toInstant(), null)).toList();
            return new FilePagePojo(entries, result.isTruncated() ? result.getNextContinuationToken() : null);
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("读取 OSS 文件目录失败", ex);
        }
    }

    @Override
    public FilePagePojo.Entry metadata(String key) {
        try {
            ObjectMetadata item = client.getObjectMetadata(getBucket(), key);
            return new FilePagePojo.Entry(key, item.getContentLength(), item.getLastModified().toInstant(), item.getContentType());
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("读取 OSS 文件信息失败", ex);
        }
    }

    @Override
    public FileLinkVo signRead(String key, String disposition, String contentType, Date expires) {
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(getBucket(), key);
        request.setExpiration(expires);
        ResponseHeaderOverrides headers = new ResponseHeaderOverrides();
        headers.setContentDisposition(disposition);
        headers.setContentType(contentType);
        headers.setCacheControl("private, no-store");
        request.setResponseHeaders(headers);
        try {
            return new FileLinkVo().setUrl(client.generatePresignedUrl(request).toExternalForm());
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("生成 OSS 文件访问地址失败", ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(getBucket(), key);
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("删除 OSS 文件失败", ex);
        }
    }
}
