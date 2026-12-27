package com.ruoyi.framework.web.service;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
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
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
public class MinioFileStorage implements IFileStorage {
    private final MinioClient client;
    private final StorageProperties.Minio config;

    public MinioFileStorage(StorageProperties properties) {
        config = properties.getMinio();
        if (config == null || StrUtil.hasBlank(config.getEndpoint(), config.getBucket(), config.getRegion(),
                config.getAccessKey(), config.getSecretKey())) {
            throw new IllegalArgumentException("MinIO 配置不完整");
        }
        client = MinioClient.builder().endpoint(config.getEndpoint()).region(config.getRegion())
                .credentials(config.getAccessKey(), config.getSecretKey()).build();
    }

    @PreDestroy
    public void close() throws Exception {
        client.close();
    }

    @Override
    public String getBucket() {
        return "minio:" + config.getBucket();
    }

    @Override
    public String getResourceHost() {
        return StrUtil.removeSuffix(config.getEndpoint(), "/") + "/" + config.getBucket();
    }

    @Override
    public FileUploadVo signUpload(String key, String contentType, Long size, boolean probe) {
        PostPolicy policy = new PostPolicy(config.getBucket(), ZonedDateTime.now(ZoneOffset.UTC).plusSeconds(Constants.FILE_POLICY_SECONDS));
        FileUploadVo form = new FileUploadVo().setHost(getUploadHost()).setSuccessActionStatus(HttpStatus.SUCCESS)
                .field("key", key).field("Content-Type", contentType)
                .field("success_action_status", String.valueOf(HttpStatus.SUCCESS));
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

    @Override
    public FilePagePojo.Entry metadata(String key) {
        try {
            StatObjectResponse item = client.statObject(StatObjectArgs.builder().bucket(config.getBucket()).object(key).build());
            return new FilePagePojo.Entry(key, item.size(), item.lastModified().toInstant(), item.contentType());
        } catch (Exception ex) {
            throw IFileStorage.failure("读取 MinIO 文件信息失败", ex);
        }
    }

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

    @Override
    public void delete(String key) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(config.getBucket()).object(key).build());
        } catch (Exception ex) {
            throw IFileStorage.failure("删除 MinIO 文件失败", ex);
        }
    }
}
