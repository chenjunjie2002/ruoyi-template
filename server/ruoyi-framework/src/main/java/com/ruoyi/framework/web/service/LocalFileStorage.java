package com.ruoyi.framework.web.service;

import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.pojo.LocalFileTicketPojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.framework.config.properties.StorageProperties;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.converter.ResourceRegionHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static com.ruoyi.common.constant.FileConstants.*;
import static jakarta.servlet.http.HttpServletResponse.*;

/** 若依本地存储。头像和业务附件沿用 /profile，私有资源与该目录同级。 */
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "local")
public class LocalFileStorage implements IFileStorage {
    /** 保存短期上传、探测和读取票据的 Redis 模板。 */
    private final StringRedisTemplate redis;
    /** 生成本地存储接口地址的基础 URL。 */
    private final String baseUrl;
    /** 本地公开文件的根目录。 */
    private final Path profile;
    /** 与公开文件隔离的私有文件根目录。 */
    private final Path privateRoot;

    /**
     * 初始化本地私有文件目录和临时票据服务。
     *
     * @param properties 本地访问地址配置
     * @param redis 缓存访问票据的 Redis 服务
     * @param directory 本地文件根目录
     */
    public LocalFileStorage(StorageProperties properties, StringRedisTemplate redis,
                            @Value("${ruoyi.profile}") String directory) {
        this.redis = redis;
        this.baseUrl = StrUtil.removeSuffix(properties.getLocalUrl(), "/");
        this.profile = Path.of(directory).toAbsolutePath().normalize();
        if (profile.getParent() == null || StrUtil.isBlank(baseUrl)) {
            throw new IllegalArgumentException("请指定本地上传目录及对外访问地址");
        }
        this.privateRoot = profile.resolveSibling(profile.getFileName() + "-private");
    }

    /**
     * 获取文件登记使用的存储空间标识，避免跨存储空间误操作同名对象。
     *
     * @return 与文件元数据对应的存储空间名
     */
    @Override
    public String getBucket() {
        return "local:profile";
    }

    /**
     * 取得客户端访问公开资源时使用的地址前缀。
     *
     * @return 公开资源根地址
     */
    @Override
    public String getResourceHost() {
        return baseUrl + Constants.RESOURCE_PREFIX;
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
        LocalFileTicketPojo payload = new LocalFileTicketPojo(key, size, contentType, null);
        Duration ttl = Duration.ofSeconds(Constants.FILE_POLICY_SECONDS);
        FileUploadVo form = new FileUploadVo().setHost(baseUrl + LOCAL_API + "/upload")
                .setSuccessActionStatus(SC_NO_CONTENT).setTicket(issue(LOCAL_UPLOAD, payload, ttl));
        if (probe) {
            form.setProbeUrl(baseUrl + LOCAL_API + "/probe").setProbeTicket(issue(LOCAL_PROBE, payload, ttl));
        }
        return form;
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
        LocalFileTicketPojo payload = new LocalFileTicketPojo(key, null, contentType, disposition);
        return new FileLinkVo().setUrl(baseUrl + LOCAL_API + "/read")
                .setTicket(issue(LOCAL_READ, payload, Duration.between(Instant.now(), expires.toInstant())));
    }

    /**
     * 生成随机票据并按操作类型缓存授权内容。
     *
     * @param prefix 区分操作类型的缓存键前缀
     * @param payload 票据绑定的授权信息
     * @param ttl 票据有效期
     * @return 提供给客户端的票据
     */
    private String issue(String prefix, LocalFileTicketPojo payload, Duration ttl) {
        String ticket = UUID.randomUUID().toString();
        redis.opsForValue().set(prefix + ticket, JSONUtil.toJsonStr(payload), ttl);
        return ticket;
    }

    /**
     * 核验票据并在领取上传授权时一次性消费凭据。
     *
     * @param prefix 操作类型对应的缓存键前缀
     * @param ticket 客户端提交的访问票据
     * @return 票据对应的授权内容，校验失败时为 null
     */
    private LocalFileTicketPojo claim(String prefix, String ticket) {
        String data = LOCAL_UPLOAD.equals(prefix) ? redis.opsForValue().getAndDelete(prefix + ticket)
                : redis.opsForValue().get(prefix + ticket);
        return data == null ? null : JSONUtil.toBean(data, LocalFileTicketPojo.class);
    }

    /**
     * 校验对象键及符号链接，限制文件访问范围。
     *
     * @param key 存储对象键
     * @return 私有目录内的规范化路径
     */
    private Path resolve(String key) {
        boolean resource = key.startsWith(RESOURCE_PREFIX);
        if (!(resource ? RESOURCE_OBJECT : BUSINESS_OBJECT).matcher(key).matches()) {
            throw new ServiceException("文件对象路径无效");
        }
        Path root = resource ? privateRoot : profile;
        Path file = root.resolve(key).normalize();
        if (!file.startsWith(root)) throw new ServiceException("文件对象路径无效");
        for (Path part = file; part != null && part.startsWith(root); part = part.getParent()) {
            if (Files.isSymbolicLink(part)) throw new ServiceException("文件路径包含符号链接");
        }
        return file;
    }

    /**
     * 消费上传票据并校验文件内容，禁止覆盖已有对象。
     *
     * @param ticket 一次性上传票据
     * @param file 客户端提交的文件
     * @param response 写入上传结果状态码的响应
     * @throws IOException 写入上传文件或发送响应失败时
     */
    public void upload(String ticket, byte[] file, HttpServletResponse response) throws IOException {
        LocalFileTicketPojo grant = claim(LOCAL_UPLOAD, ticket);
        if (grant == null) {
            response.setStatus(SC_FORBIDDEN);
            return;
        }
        if (file.length == 0 || file.length > Constants.FILE_MAX_BYTES
                || grant.getSize() != null && file.length != grant.getSize()) {
            response.setStatus(SC_BAD_REQUEST);
            return;
        }
        Path target = resolve(grant.getKey());
        Files.createDirectories(target.getParent());
        // 临时文件不在公开目录内。仅当上传完整且未被其他请求写入时才发布。
        Files.createDirectories(privateRoot);
        Path temp = Files.createTempFile(privateRoot, "upload-", ".part");
        try {
            Files.write(temp, file);
            if (grant.getContentType().startsWith("image/")) {
                String image = FileTypeUtil.getType(temp.toFile());
                if (!grant.getContentType().equals("image/" + ("jpg".equals(image) ? "jpeg" : image))) {
                    response.setStatus(SC_BAD_REQUEST);
                    return;
                }
            }
            Files.move(temp, target);
            response.setStatus(SC_NO_CONTENT);
        } catch (FileAlreadyExistsException ex) {
            response.setStatus(SC_CONFLICT);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * 核验探测票据并查询本地文件是否已上传。
     *
     * @param ticket 探测票据
     * @param response 写入授权失败或文件缺失状态的响应
     * @return 已上传文件的字节数及处理结果
     * @throws IOException 读取文件大小或发送探测响应失败时
     */
    public R<Long> probe(String ticket, HttpServletResponse response) throws IOException {
        LocalFileTicketPojo grant = claim(LOCAL_PROBE, ticket);
        if (grant == null) {
            response.setStatus(SC_FORBIDDEN);
            return R.no(SC_FORBIDDEN, "文件探测凭证已失效");
        }
        Path path = resolve(grant.getKey());
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            response.setStatus(SC_NOT_FOUND);
            return R.no(SC_NOT_FOUND, "文件不存在");
        }
        return R.ok(Files.size(path));
    }

    /**
     * 核验读取票据并返回完整文件或指定字节区间。
     *
     * @param ticket 文件读取票据
     * @param range 客户端的 Range 请求头
     * @param response 写入文件内容和范围信息的响应
     * @throws IOException 读取文件内容或写入客户端响应失败时
     */
    public void read(String ticket, String range, HttpServletResponse response) throws IOException {
        LocalFileTicketPojo grant = claim(LOCAL_READ, ticket);
        if (grant == null) {
            response.setStatus(SC_FORBIDDEN);
            return;
        }
        Path file = resolve(grant.getKey());
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            response.setStatus(SC_NOT_FOUND);
            return;
        }
        response.setContentType(grant.getContentType());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, grant.getDisposition());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private, no-store");
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        if (StrUtil.isNotBlank(range)) {
            try {
                List<ResourceRegion> region = HttpRange.toResourceRegions(HttpRange.parseRanges(range), new FileSystemResource(file));
                response.setStatus(SC_PARTIAL_CONTENT);
                new ResourceRegionHttpMessageConverter().write(region, null, new ServletServerHttpResponse(response));
            } catch (IllegalArgumentException ex) {
                response.setStatus(SC_REQUESTED_RANGE_NOT_SATISFIABLE);
                response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + Files.size(file));
            }
            return;
        }
        response.setContentLengthLong(Files.size(file));
        Files.copy(file, response.getOutputStream());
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
        if (!prefix.startsWith(RESOURCE_PREFIX)) throw new ServiceException("文件目录无效");
        Path directory = privateRoot.resolve(prefix).normalize();
        if (!directory.startsWith(privateRoot.resolve(RESOURCE_PREFIX)) || Files.isSymbolicLink(directory)) {
            throw new ServiceException("文件目录无效");
        }
        if (!Files.isDirectory(directory)) return new FilePagePojo(List.of(), null);
        try (Stream<Path> paths = Files.walk(directory)) {
            List<String> keys = paths.filter((Path p) -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .map((Path p) -> privateRoot.relativize(p).toString().replace('\\', '/'))
                    .filter((String key) -> RESOURCE_OBJECT.matcher(key).matches())
                    .filter((String key) -> continuation == null || key.compareTo(continuation) > 0)
                    .sorted().limit(limit + 1L).toList();
            List<FilePagePojo.Entry> items = keys.stream().limit(limit).map(this::metadata).toList();
            return new FilePagePojo(items, keys.size() > limit ? items.getLast().getKey() : null);
        } catch (IOException | UncheckedIOException ex) {
            throw IFileStorage.failure("读取本地资源目录失败", ex);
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
            Path path = resolve(key);
            BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            return new FilePagePojo.Entry(key, attrs.size(), attrs.lastModifiedTime().toInstant(), Files.probeContentType(path));
        } catch (IOException ex) {
            throw IFileStorage.failure("读取本地文件信息失败", ex);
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
            Files.deleteIfExists(resolve(key));
        } catch (IOException ex) {
            throw IFileStorage.failure("删除本地文件失败", ex);
        }
    }
}
