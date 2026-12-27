package com.ruoyi;

import cn.hutool.core.codec.Base64;
import cn.hutool.json.JSONUtil;
import com.aliyun.oss.OSS;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.core.domain.dto.LocalFileProbeDto;
import com.ruoyi.common.core.domain.dto.LocalFileReadDto;
import com.ruoyi.common.core.domain.dto.LocalFileUploadDto;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.filter.RepeatableFilter;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.FileRequestBodyAdvice;
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.framework.config.properties.OssProperties;
import com.ruoyi.framework.config.properties.StorageProperties;
import com.ruoyi.framework.web.service.CosFileStorage;
import com.ruoyi.framework.web.service.LocalFileStorage;
import com.ruoyi.framework.web.service.MinioFileStorage;
import com.ruoyi.framework.web.service.OssFileStorage;
import com.ruoyi.web.controller.business.LocalFileController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 使用测试密钥离线生成各家 SDK 的签名，不请求云端。 */
class FileStorageTest {
    /** 离线签名使用的测试存储桶。 */
    private static final String BUCKET = "sample-1234567890";
    /** 含中文、空格和加号的测试对象键。 */
    private static final String KEY = "resources/1/1234567890abcdef1234567890abcdef/示例 + 1.png";
    /** 仅供离线构造签名的测试密钥。 */
    private static final String SECRET = "test-only-signing-secret";

    /** 验证 OSS 使用配置的存储桶及第四版签名。 */
    @Test
    void ossUsesExistingBucketAndV4() {
        OssProperties config = new OssProperties();
        config.setRegion("cn-hangzhou");
        config.setBucket(BUCKET);
        config.setAccessKeyId("test-only-id");
        config.setAccessKeySecret(SECRET);
        config.setDomain("cdn.example.com");
        OSS client = new ServerConfig().ossClient(config);
        try {
            OssFileStorage storage = new OssFileStorage(config, client);
            assertThat(storage.getResourceHost()).isEqualTo("https://cdn.example.com");
            assertThat(storage.getBucket()).isEqualTo(BUCKET);
            String policy = verify(storage, "x-oss-signature");
            assertThat(policy).contains("OSS4-HMAC-SHA256", "x-oss-object-acl", "private", "x-oss-forbid-overwrite");
        } finally {
            client.shutdown();
        }
    }

    /** 验证 COS 私有上传策略和读取响应头签名。 */
    @Test
    void cosSignsPrivateUploadsAndReadHeaders() {
        StorageProperties config = new StorageProperties();
        StorageProperties.Cos cos = new StorageProperties.Cos();
        cos.setBucket(BUCKET);
        cos.setRegion("ap-guangzhou");
        cos.setSecretId("test-only-id");
        cos.setSecretKey(SECRET);
        config.setCos(cos);
        CosFileStorage storage = new CosFileStorage(config);
        try {
            assertThat(storage.getBucket()).isEqualTo("cos:" + BUCKET);
            String policy = verify(storage, "q-signature");
            assertThat(policy).contains("q-sign-time", "\"acl\":\"private\"", "x-cos-forbid-overwrite");
        } finally {
            storage.close();
        }
    }

    /**
     * 验证 MinIO 使用路径式存储桶地址和表单上传策略。
     *
     * @throws Exception 生成 MinIO 预签名或释放客户端失败时
     */
    @Test
    void minioUsesPathStyleAndPostPolicy() throws Exception {
        StorageProperties config = new StorageProperties();
        StorageProperties.Minio minio = new StorageProperties.Minio();
        minio.setBucket(BUCKET);
        minio.setEndpoint("http://127.0.0.1:9000");
        minio.setRegion("us-east-1");
        minio.setAccessKey("test-only-id");
        minio.setSecretKey(SECRET);
        config.setMinio(minio);
        MinioFileStorage storage = new MinioFileStorage(config);
        try {
            assertThat(storage.getBucket()).isEqualTo("minio:" + BUCKET);
            assertThat(storage.getResourceHost()).endsWith("/" + BUCKET);
            assertThat(verify(storage, "x-amz-signature")).contains("AWS4-HMAC-SHA256");
        } finally {
            storage.close();
        }
    }

    /**
     * 验证本地存储的 JSON 票据及二进制读取授权。
     *
     * @param directory 隔离文件操作的临时目录
     * @throws Exception 读写本地测试文件或模拟响应失败时
     */
    @Test
    void localStorageAcceptsJsonTicketsAndProtectsBinaryReads(@TempDir Path directory) throws Exception {
        StorageProperties config = new StorageProperties();
        config.setLocalUrl("https://storage.example.test");
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        Map<String, String> tickets = new HashMap<String, String>();
        doAnswer((InvocationOnMock call) -> {
            tickets.put(call.getArgument(0), call.getArgument(1));
            return null;
        }).when(values).set(anyString(), anyString(), any(Duration.class));
        when(values.get(anyString())).thenAnswer((InvocationOnMock call) -> tickets.get(call.getArgument(0)));
        when(values.getAndDelete(anyString())).thenAnswer((InvocationOnMock call) -> tickets.remove(call.getArgument(0)));

        LocalFileStorage local = new LocalFileStorage(config, redis, directory.resolve("profile").toString());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new LocalFileController(local))
                .setControllerAdvice(new FileRequestBodyAdvice()).addFilters(new RepeatableFilter()).build();
        FileUploadVo token = local.signUpload(KEY, MediaType.APPLICATION_OCTET_STREAM_VALUE, 4L, true);
        assertThat(token.getHost()).endsWith("/common/storage/upload");
        assertThat(token.getProbeUrl()).endsWith("/common/storage/probe");
        ObjectMapper json = new ObjectMapper();
        byte[] body = json.writeValueAsBytes(new LocalFileUploadDto(token.getTicket(), new byte[]{1, 2, 3, 4}));
        byte[] probe = json.writeValueAsBytes(new LocalFileProbeDto(token.getProbeTicket()));
        mvc.perform(post("/common/storage/probe").contentType(MediaType.APPLICATION_JSON).content(probe))
                .andExpect(status().isNotFound());
        mvc.perform(post("/common/storage/upload").servletPath("/common/storage/upload")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
        mvc.perform(post("/common/storage/upload").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/common/storage/probe").contentType(MediaType.APPLICATION_JSON).content(probe))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(4));
        FileLinkVo link = local.signRead(KEY, "attachment", MediaType.APPLICATION_OCTET_STREAM_VALUE,
                Date.from(Instant.now().plusSeconds(120)));
        assertThat(link.getUrl()).endsWith("/common/storage/read");
        byte[] read = json.writeValueAsBytes(new LocalFileReadDto(link.getTicket()));
        mvc.perform(post("/common/storage/read").contentType(MediaType.APPLICATION_JSON).content(read))
                .andExpect(status().isOk()).andExpect(content().bytes(new byte[]{1, 2, 3, 4}));
        mvc.perform(post("/common/storage/read").contentType(MediaType.APPLICATION_JSON).content(read)
                        .header("Range", "bytes=1-2"))
                .andExpect(status().isPartialContent()).andExpect(content().bytes(new byte[]{2, 3}));
        mvc.perform(post("/common/storage/read").contentType(MediaType.APPLICATION_JSON).content(probe))
                .andExpect(status().isForbidden());
    }

    /**
     * 核对上传策略限制、读取签名和凭据保密性。
     *
     * @param storage 待验证的存储实现
     * @param signature 上传表单的签名字段名
     * @return 解码后的上传策略条件
     */
    private String verify(IFileStorage storage, String signature) {
        FileUploadVo token = storage.signUpload(KEY, "image/png", 1337L, true);
        assertThat(token.getProbeUrl()).isNotBlank();
        assertThat(token.getFields()).extracting(FileUploadVo.FormField::getName)
                .contains("policy", "key", "success_action_status", signature).doesNotHaveDuplicates();
        assertThat(JSONUtil.toJsonStr(token)).doesNotContain(SECRET);
        String encoded = token.getFields().stream()
                .filter((FileUploadVo.FormField f) -> "policy".equals(f.getName()))
                .findFirst().orElseThrow().getValue();
        String policy = JSONUtil.parseObj(Base64.decodeStr(encoded)).getJSONArray("conditions").toString();
        assertThat(policy).contains(BUCKET, "1337", "content-length-range", "image/png", KEY);
        assertThat(storage.signRead(KEY, "attachment", "image/png", Date.from(Instant.now().plusSeconds(120))).getUrl())
                .contains("response-content-disposition", "response-content-type").doesNotContain(SECRET);
        return policy;
    }
}
