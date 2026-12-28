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
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.properties.OssProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

/** 阿里云 OSS 存储实现，支持表单直传、签名读取和对象管理。 */
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "oss", matchIfMissing = true)
public class OssFileStorage implements IFileStorage {
    /** OSS 存储桶、地域和访问域名配置。 */
    private final OssProperties config;
    /** 延迟初始化的 OSS 客户端。 */
    private final OSS client;

    /**
     * 绑定阿里云存储配置及延迟加载的 OSS 客户端。
     *
     * @param config OSS 存储配置
     * @param client 操作存储对象的客户端
     */
    public OssFileStorage(OssProperties config, @Lazy OSS client) {
        this.config = config;
        this.client = client;
    }

    /**
     * 检查当前存储后端是否具备服务所需的配置。
     *
     * @return 可以使用该存储时为 true
     */
    @Override
    public boolean isConfigured() {
        return config.isConfigured();
    }

    /**
     * 获取文件登记使用的存储空间标识，避免跨存储空间误操作同名对象。
     *
     * @return 与文件元数据对应的存储空间名
     */
    @Override
    public String getBucket() {
        return config.getBucket();
    }

    /**
     * 取得客户端访问公开资源时使用的地址前缀。
     *
     * @return 公开资源根地址
     */
    @Override
    public String getResourceHost() {
        return config.getResourceHost();
    }

    /**
     * 取得客户端提交上传请求的地址前缀。
     *
     * @return 上传根地址
     */
    @Override
    public String getUploadHost() {
        return config.getUploadHost();
    }

    /**
     * 为单个对象签发上传凭据，可同时签发重试前的探测凭据。
     *
     * @param key 服务端分配的对象键
     * @param contentType 允许上传的媒体类型
     * @param size 指定的文件字节数，未指定时使用全局大小限制
     * @param probe 是否需要探测已上传对象
     * @return 上传地址、签名或本地票据及成功状态码
     */
    @Override
    public FileUploadVo signUpload(String key, String contentType, Long size, boolean probe) {
        FileUploadVo form = new FileUploadVo().setHost(getUploadHost()).setSuccessActionStatus(HttpStatus.OK.value());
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

    /**
     * 按对象键前缀分批列出文件。
     *
     * @param prefix 限定扫描范围的键前缀
     * @param continuation 上一次返回的游标，首批传 null
     * @param limit 本批最多读取的对象数
     * @return 对象元数据及下一批游标
     */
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

    /**
     * 读取单个文件的存储信息。
     *
     * @param key 待读取的对象键
     * @return 文件大小、修改时间等元数据
     */
    @Override
    public FilePagePojo.Entry metadata(String key) {
        try {
            ObjectMetadata item = client.getObjectMetadata(getBucket(), key);
            return new FilePagePojo.Entry(key, item.getContentLength(), item.getLastModified().toInstant(), item.getContentType());
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("读取 OSS 文件信息失败", ex);
        }
    }

    /**
     * 为预览或下载签发临时访问凭据。
     *
     * @param key 可访问的对象键
     * @param disposition 响应的 Content-Disposition 值
     * @param contentType 读取时使用的媒体类型
     * @param expires 凭据过期时间
     * @return 临时地址及本地模式所需的读取票据
     */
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

    /**
     * 从当前存储空间移除指定文件。
     *
     * @param key 待删除的对象键
     */
    @Override
    public void delete(String key) {
        try {
            client.deleteObject(getBucket(), key);
        } catch (OSSException | ClientException ex) {
            throw IFileStorage.failure("删除 OSS 文件失败", ex);
        }
    }
}
