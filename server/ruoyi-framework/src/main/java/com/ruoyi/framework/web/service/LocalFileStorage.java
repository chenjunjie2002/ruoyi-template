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
    private final StringRedisTemplate redis;
    private final String baseUrl;
    private final Path profile;
    private final Path privateRoot;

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

    @Override
    public String getBucket() {
        return "local:profile";
    }

    @Override
    public String getResourceHost() {
        return baseUrl + Constants.RESOURCE_PREFIX;
    }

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

    @Override
    public FileLinkVo signRead(String key, String disposition, String contentType, Date expires) {
        LocalFileTicketPojo payload = new LocalFileTicketPojo(key, null, contentType, disposition);
        return new FileLinkVo().setUrl(baseUrl + LOCAL_API + "/read")
                .setTicket(issue(LOCAL_READ, payload, Duration.between(Instant.now(), expires.toInstant())));
    }

    private String issue(String prefix, LocalFileTicketPojo payload, Duration ttl) {
        String ticket = UUID.randomUUID().toString();
        redis.opsForValue().set(prefix + ticket, JSONUtil.toJsonStr(payload), ttl);
        return ticket;
    }

    private LocalFileTicketPojo claim(String prefix, String ticket) {
        String data = LOCAL_UPLOAD.equals(prefix) ? redis.opsForValue().getAndDelete(prefix + ticket)
                : redis.opsForValue().get(prefix + ticket);
        return data == null ? null : JSONUtil.toBean(data, LocalFileTicketPojo.class);
    }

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

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException ex) {
            throw IFileStorage.failure("删除本地文件失败", ex);
        }
    }
}
