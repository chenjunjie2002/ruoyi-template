package com.ruoyi.framework.web.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSSigner;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.model.COSObjectSummary;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.ListObjectsRequest;
import com.qcloud.cos.model.ObjectListing;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.ResponseHeaderOverrides;
import com.qcloud.cos.region.Region;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.properties.StorageProperties;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

/** 腾讯云 COS 存储实现，支持表单直传、签名读取和对象管理。 */
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "cos")
public class CosFileStorage implements IFileStorage {
    /** 用于签名和操作存储对象的 COS 客户端。 */
    private final COSClient client;
    /** COS 存储桶及地域配置。 */
    private final StorageProperties.Cos config;

    /**
     * 根据腾讯云凭据和地域初始化 COS 客户端。
     *
     * @param properties COS 存储配置
     */
    public CosFileStorage(StorageProperties properties) {
        config = properties.getCos();
        if (config == null || StrUtil.hasBlank(config.getBucket(), config.getRegion(),
                config.getSecretId(), config.getSecretKey())) {
            throw new IllegalArgumentException("COS 配置不完整");
        }
        ClientConfig settings = new ClientConfig(new Region(config.getRegion()));
        settings.setHttpProtocol(HttpProtocol.https);
        client = new COSClient(new BasicCOSCredentials(config.getSecretId(), config.getSecretKey()), settings);
    }

    /** 关闭 COS 客户端并释放连接资源。 */
    @PreDestroy
    public void close() {
        client.shutdown();
    }

    /**
     * 获取文件登记使用的存储空间标识，避免跨存储空间误操作同名对象。
     *
     * @return 与文件元数据对应的存储空间名
     */
    @Override
    public String getBucket() {
        return "cos:" + config.getBucket();
    }

    /**
     * 取得客户端访问公开资源时使用的地址前缀。
     *
     * @return 公开资源根地址
     */
    @Override
    public String getResourceHost() {
        return "https://" + config.getBucket() + ".cos." + config.getRegion() + ".myqcloud.com";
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
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expires = now.plusSeconds(Constants.FILE_POLICY_SECONDS);
        String keyTime = now.getEpochSecond() + ";" + expires.getEpochSecond();
        FileUploadVo form = new FileUploadVo().setHost(getUploadHost()).setSuccessActionStatus(HttpStatus.OK.value())
                .field("key", key).field("Content-Type", contentType)
                .field("success_action_status", String.valueOf(HttpStatus.OK.value()))
                .field("x-cos-forbid-overwrite", "true")
                .field("q-sign-algorithm", "sha1").field("q-ak", config.getSecretId()).field("q-key-time", keyTime);
        if (key.startsWith(FileConstants.RESOURCE_PREFIX)) form.field("acl", "private");
        JSONArray conditions = JSONUtil.createArray();
        conditions.add(JSONUtil.createObj().set("bucket", config.getBucket()));
        conditions.add(List.of("content-length-range", size == null ? 1L : size, size == null ? Constants.FILE_MAX_BYTES : size));
        for (FileUploadVo.FormField field : form.getFields()) {
            String name = "q-key-time".equals(field.getName()) ? "q-sign-time" : field.getName();
            conditions.add(JSONUtil.createObj().set(name, field.getValue()));
        }
        String policy = JSONUtil.createObj().set("expiration", expires.toString()).set("conditions", conditions).toString();
        try {
            if (probe) {
                GeneratePresignedUrlRequest head = new GeneratePresignedUrlRequest(config.getBucket(), key, HttpMethodName.HEAD);
                head.setExpiration(Date.from(expires));
                form.setProbeUrl(client.generatePresignedUrl(head).toExternalForm());
            }
            return form.field("policy", Base64.encode(policy)).field("q-signature",
                    new COSSigner().buildPostObjectSignature(config.getSecretKey(), keyTime, policy));
        } catch (CosClientException ex) {
            throw IFileStorage.failure("COS 上传签名失败", ex);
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
        ListObjectsRequest request = new ListObjectsRequest();
        request.setBucketName(config.getBucket());
        request.setPrefix(prefix);
        request.setMaxKeys(limit);
        if (StrUtil.isNotBlank(continuation)) request.setMarker(continuation);
        try {
            ObjectListing result = client.listObjects(request);
            List<FilePagePojo.Entry> entries = result.getObjectSummaries().stream().map((COSObjectSummary item) -> new FilePagePojo.Entry(
                    item.getKey(), item.getSize(), item.getLastModified().toInstant(), null)).toList();
            return new FilePagePojo(entries, result.isTruncated() ? result.getNextMarker() : null);
        } catch (CosClientException ex) {
            throw IFileStorage.failure("读取 COS 文件目录失败", ex);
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
            ObjectMetadata item = client.getObjectMetadata(config.getBucket(), key);
            return new FilePagePojo.Entry(key, item.getContentLength(), item.getLastModified().toInstant(), item.getContentType());
        } catch (CosClientException ex) {
            throw IFileStorage.failure("读取 COS 文件信息失败", ex);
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
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(config.getBucket(), key);
        request.setExpiration(expires);
        request.setResponseHeaders(new ResponseHeaderOverrides().withContentDisposition(disposition)
                .withContentType(contentType).withCacheControl("private, no-store"));
        try {
            return new FileLinkVo().setUrl(client.generatePresignedUrl(request).toExternalForm());
        } catch (CosClientException ex) {
            throw IFileStorage.failure("生成 COS 文件访问地址失败", ex);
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
            client.deleteObject(config.getBucket(), key);
        } catch (CosClientException ex) {
            throw IFileStorage.failure("删除 COS 文件失败", ex);
        }
    }
}
