package com.ruoyi;

import cn.hutool.core.codec.Base64;
import cn.hutool.json.JSONUtil;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.framework.config.properties.OssProperties;
import com.ruoyi.framework.config.properties.StorageProperties;
import com.ruoyi.framework.web.service.CosFileStorage;
import com.ruoyi.framework.web.service.MinioFileStorage;
import com.ruoyi.framework.web.service.OssFileStorage;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/** 使用测试密钥离线生成各家 SDK 的签名，不请求云端。 */
class FileStorageTest {
    private static final String BUCKET = "sample-1234567890";
    private static final String KEY = "resources/1/1234567890abcdef1234567890abcdef/示例 + 1.png";
    private static final String SECRET = "test-only-signing-secret";

    @Test
    void ossUsesExistingBucketAndV4() {
        var config = new OssProperties();
        config.setRegion("cn-hangzhou");
        config.setBucket(BUCKET);
        config.setAccessKeyId("test-only-id");
        config.setAccessKeySecret(SECRET);
        config.setDomain("cdn.example.com");
        var client = new ServerConfig().ossClient(config);
        try {
            var storage = new OssFileStorage(config, client);
            assertThat(storage.getResourceHost()).isEqualTo("https://cdn.example.com");
            assertThat(storage.getBucket()).isEqualTo(BUCKET);
            String policy = verify(storage, "x-oss-signature");
            assertThat(policy).contains("OSS4-HMAC-SHA256", "x-oss-object-acl", "private", "x-oss-forbid-overwrite");
        } finally {
            client.shutdown();
        }
    }

    @Test
    void cosSignsPrivateUploadsAndReadHeaders() {
        var config = new StorageProperties();
        var cos = new StorageProperties.Cos();
        cos.setBucket(BUCKET);
        cos.setRegion("ap-guangzhou");
        cos.setSecretId("test-only-id");
        cos.setSecretKey(SECRET);
        config.setCos(cos);
        var storage = new CosFileStorage(config);
        try {
            assertThat(storage.getBucket()).isEqualTo("cos:" + BUCKET);
            String policy = verify(storage, "q-signature");
            assertThat(policy).contains("q-sign-time", "\"acl\":\"private\"", "x-cos-forbid-overwrite");
        } finally {
            storage.close();
        }
    }

    @Test
    void minioUsesPathStyleAndPostPolicy() throws Exception {
        var config = new StorageProperties();
        var minio = new StorageProperties.Minio();
        minio.setBucket(BUCKET);
        minio.setEndpoint("http://127.0.0.1:9000");
        minio.setRegion("us-east-1");
        minio.setAccessKey("test-only-id");
        minio.setSecretKey(SECRET);
        config.setMinio(minio);
        var storage = new MinioFileStorage(config);
        try {
            assertThat(storage.getBucket()).isEqualTo("minio:" + BUCKET);
            assertThat(storage.getResourceHost()).endsWith("/" + BUCKET);
            assertThat(verify(storage, "x-amz-signature")).contains("AWS4-HMAC-SHA256");
        } finally {
            storage.close();
        }
    }

    private String verify(IFileStorage storage, String signature) {
        var token = storage.signUpload(KEY, "image/png", 1337L, true);
        assertThat(token.getProbeUrl()).isNotBlank();
        assertThat(token.getFields()).extracting(FileUploadVo.FormField::getName)
                .contains("policy", "key", "success_action_status", signature).doesNotHaveDuplicates();
        assertThat(JSONUtil.toJsonStr(token)).doesNotContain(SECRET);
        String encoded = token.getFields().stream().filter(f -> "policy".equals(f.getName())).findFirst().orElseThrow().getValue();
        String policy = JSONUtil.parseObj(Base64.decodeStr(encoded)).getJSONArray("conditions").toString();
        assertThat(policy).contains(BUCKET, "1337", "content-length-range", "image/png", KEY);
        assertThat(storage.signRead(KEY, "attachment", "image/png", Date.from(Instant.now().plusSeconds(120))))
                .contains("response-content-disposition", "response-content-type").doesNotContain(SECRET);
        return policy;
    }
}
