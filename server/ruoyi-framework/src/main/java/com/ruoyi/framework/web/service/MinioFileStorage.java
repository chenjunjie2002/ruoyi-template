package com.ruoyi.framework.web.service;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.properties.StorageProperties;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.PostPolicy;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import io.minio.messages.Item;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;

/** MinIO 存储实现，支持表单直传、签名读取和对象管理。 */
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
public class MinioFileStorage implements IFileStorage {
    /** 用于签名和操作存储对象的 MinIO 客户端。 */
    private final MinioClient client;
    /** MinIO 服务地址及存储桶配置。 */
    private final StorageProperties.Minio config;

    /**
     * 使用服务端点和访问凭据初始化 MinIO 客户端。
     *
     * @param properties MinIO 存储配置
     */
    public MinioFileStorage(StorageProperties properties) {
        config = properties.getMinio();
        if (config == null || StrUtil.hasBlank(config.getEndpoint(), config.getBucket(), config.getRegion(),
                config.getAccessKey(), config.getSecretKey())) {
            throw new IllegalArgumentException("MinIO 配置不完整");
        }
        client = MinioClient.builder().endpoint(config.getEndpoint()).region(config.getRegion())
                .credentials(config.getAccessKey(), config.getSecretKey()).build();
    }

    /**
     * 关闭 MinIO 客户端并释放连接资源。
     *
     * @throws Exception 关闭 MinIO 客户端失败时
     */
    @PreDestroy
    public void close() throws Exception {
        client.close();
    }

    /**
     * 获取文件登记使用的存储空间标识，避免跨存储空间误操作同名对象。
     *
     * @return 与文件元数据对应的存储空间名
     */
    @Override
    public String getBucket() {
        return "minio:" + config.getBucket();
    }

    /**
     * 取得客户端访问公开资源时使用的地址前缀。
     *
     * @return 公开资源根地址
     */
    @Override
    public String getResourceHost() {
        return StrUtil.removeSuffix(config.getEndpoint(), "/") + "/" + config.getBucket();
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
        PostPolicy policy = new PostPolicy(config.getBucket(), ZonedDateTime.now(ZoneOffset.UTC).plusSeconds(Constants.FILE_POLICY_SECONDS));
        FileUploadVo form = new FileUploadVo().setHost(getUploadHost()).setSuccessActionStatus(HttpStatus.OK.value())
                .field("key", key).field("Content-Type", contentType)
                .field("success_action_status", String.valueOf(HttpStatus.OK.value()));
        for (FileUploadVo.FormField field : form.getFields()) {
            policy.addEqualsCondition(field.getName(), field.getValue());
        }
        policy.addContentLengthRangeCondition(size == null ? 1L : size, size == null ? Constants.FILE_MAX_BYTES : size);
        try {
            client.getPresignedPostFormData(policy).forEach(form::field);
            if (probe) {
                form.setProbeUrl(client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                        .bucket(config.getBucket()).object(key).method(Method.HEAD)
                        .expiry(Constants.FILE_POLICY_SECONDS).build()));
            }
            return form;
        } catch (Exception ex) {
            throw IFileStorage.failure("MinIO 上传签名失败", ex);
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
        ListObjectsArgs.Builder request = ListObjectsArgs.builder().bucket(config.getBucket()).prefix(prefix)
                .recursive(true).maxKeys(limit + 1);
        if (StrUtil.isNotBlank(continuation)) request.startAfter(continuation);
        ArrayList<FilePagePojo.Entry> entries = new ArrayList<FilePagePojo.Entry>();
        try {
            for (Result<Item> result : client.listObjects(request.build())) {
                Item item = result.get();
                if (item.isDir()) continue;
                if (entries.size() == limit) return new FilePagePojo(entries, entries.getLast().getKey());
                entries.add(new FilePagePojo.Entry(item.objectName(), item.size(), item.lastModified().toInstant(), null));
            }
            return new FilePagePojo(entries, null);
        } catch (Exception ex) {
            throw IFileStorage.failure("读取 MinIO 文件目录失败", ex);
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
            StatObjectResponse item = client.statObject(StatObjectArgs.builder().bucket(config.getBucket()).object(key).build());
            return new FilePagePojo.Entry(key, item.size(), item.lastModified().toInstant(), item.contentType());
        } catch (Exception ex) {
            throw IFileStorage.failure("读取 MinIO 文件信息失败", ex);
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
        int ttl = Math.toIntExact(Math.max(1, ChronoUnit.SECONDS.between(Instant.now(), expires.toInstant())));
        Map<String, String> headers = Map.of("response-content-disposition", disposition, "response-content-type", contentType,
                "response-cache-control", "private, no-store");
        try {
            return new FileLinkVo().setUrl(client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().bucket(config.getBucket())
                    .object(key).method(Method.GET).extraQueryParams(headers).expiry(ttl).build()));
        } catch (Exception ex) {
            throw IFileStorage.failure("生成 MinIO 文件访问地址失败", ex);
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
            client.removeObject(RemoveObjectArgs.builder().bucket(config.getBucket()).object(key).build());
        } catch (Exception ex) {
            throw IFileStorage.failure("删除 MinIO 文件失败", ex);
        }
    }
}
