package com.ruoyi.web.controller.business;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.ruoyi.common.constant.FileConstants;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.PolicyConditions;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.config.properties.OssProperties;
import com.ruoyi.common.core.domain.dto.OssUploadDto;
import com.ruoyi.common.core.domain.vo.OssUploadVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;

/**
 * 通用请求处理
 *
 * @author ruoyi
 */
@Log4j2
@RestController
@RequestMapping("/common")
public class CommonController {
    @Autowired
    private OssProperties ossProperties;

    @Lazy
    @Autowired
    private OSS ossClient;

    /**
     * 通用下载请求
     *
     * @param fileName 文件名称
     * @param delete   是否删除
     */
    @GetMapping("/download")
    public void fileDownload(String fileName, Boolean delete, HttpServletResponse response, HttpServletRequest request) {
        try {
            if (!FileUtils.checkAllowDownload(fileName)) {
                throw new Exception(StringUtils.format("文件名称({})非法，不允许下载。 ", fileName));
            }
            String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);
            String filePath = RuoYiConfig.getDownloadPath() + fileName;

            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, realFileName);
            FileUtils.writeBytes(filePath, response.getOutputStream());
            if (delete) {
                FileUtils.deleteFile(filePath);
            }
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }

    /**
     * 每次只签发一个当前用户的对象，文件内容不经过应用服务器。
     */
    @PostMapping("/uploadToken")
    public R<OssUploadVo> uploadToken(@Valid @RequestBody OssUploadDto ossUploadDto) {
        String source = ossUploadDto.getSourceKey();
        boolean resource = FileConstants.RESOURCE.equals(source);
        boolean avatar = FileConstants.AVATAR.equals(source);
        if (resource && !SecurityUtils.isAdmin() && (!SecurityUtils.hasPermi(FileConstants.UPLOAD)
                || !SecurityUtils.hasPermi(FileConstants.LIST))) {
            throw new ServiceException("没有文件上传权限");
        }
        if (FileConstants.NOTICE.equals(source) && !SecurityUtils.isAdmin()
                && !SecurityUtils.hasPermi(FileConstants.NOTICE_ADD) && !SecurityUtils.hasPermi(FileConstants.NOTICE_EDIT)) {
            throw new ServiceException("没有公告图片上传权限");
        }
        String host = ossProperties.getUploadHost();
        String bucket = ossProperties.getBucket();
        String fileName = ossUploadDto.getFileName();
        String ext = FileUtil.extName(fileName).toLowerCase(Locale.ROOT);
        if (!ReUtil.isMatch(FileConstants.FILE_NAME_PATTERN, fileName)
                || !ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext)
                || avatar && !MimeTypeUtils.getExtension(MimeTypeUtils.IMAGE_PNG).equals(ext)
                || FileConstants.NOTICE.equals(source) && !ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)) {
            throw new ServiceException("文件名称或格式不正确");
        }
        String userId = SecurityUtils.getUserId();
        // 浏览器重试只获得同一对象的签名，客户端不能直接指定对象键。移动端每次选择独立签名。
        String uploadId = ossUploadDto.getUploadId();
        String id = uploadId == null ? IdUtil.fastSimpleUUID() : DigestUtil.sha256Hex(userId + "/" + source
                + "/" + uploadId + "/" + ossUploadDto.getFileSize() + "/" + fileName).substring(0, 32);
        String prefix = avatar ? Constants.OSS_AVATAR_PREFIX : Constants.OSS_UPLOAD_PREFIX;
        String base = (resource ? FileConstants.RESOURCE_PREFIX : prefix) + userId + "/" + id;
        String key = avatar ? base + "." + ext : base + "/" + fileName;
        String publicKey = avatar ? key : base + "/" + URLUtil.encodeAll(fileName);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(now);
        String date = timestamp.substring(0, 8);
        String region = ossProperties.getRegion();
        String contentType = ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)
                ? "image/" + ("jpg".equals(ext) ? "jpeg" : ext) : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        OssUploadVo token = new OssUploadVo()
                .setHost(host)
                .setUrl(resource ? null : ossProperties.getResourceHost() + "/" + publicKey)
                .setKey(key)
                .setSignatureVersion("OSS4-HMAC-SHA256")
                .setCredential(ossProperties.getAccessKeyId() + "/" + date + "/" + region + "/oss/aliyun_v4_request")
                .setOssDate(timestamp)
                .setSuccessActionStatus(String.valueOf(HttpStatus.SUCCESS))
                .setContentType(contentType)
                .setForbidOverwrite("true");

        PolicyConditions conditions = new PolicyConditions();
        conditions.addConditionItem("bucket", bucket);
        if (resource) {
            // 资源文件和头像共用桶，签名限定资源文件的对象权限，避免继承桶的公共读设置。
            token.setObjectAcl(CannedAccessControlList.Private.toString());
            conditions.addConditionItem("x-oss-object-acl", token.getObjectAcl());
        }
        Long size = ossUploadDto.getFileSize();
        conditions.addConditionItem(PolicyConditions.COND_CONTENT_LENGTH_RANGE, size == null ? 1 : size,
                size == null ? Constants.OSS_MAX_BYTES : size);
        conditions.addConditionItem(PolicyConditions.COND_KEY, token.getKey());
        conditions.addConditionItem("x-oss-signature-version", token.getSignatureVersion());
        conditions.addConditionItem("x-oss-credential", token.getCredential());
        conditions.addConditionItem("x-oss-date", token.getOssDate());
        conditions.addConditionItem(PolicyConditions.COND_SUCCESS_ACTION_STATUS, token.getSuccessActionStatus());
        conditions.addConditionItem("content-type", token.getContentType());
        conditions.addConditionItem("x-oss-forbid-overwrite", token.getForbidOverwrite());
        try {
            Date expiration = Date.from(now.plusSeconds(Constants.OSS_POLICY_SECONDS));
            if (uploadId != null) {
                GeneratePresignedUrlRequest probe = new GeneratePresignedUrlRequest(bucket, key, HttpMethod.HEAD);
                probe.setExpiration(expiration);
                token.setProbeUrl(ossClient.generatePresignedUrl(probe).toExternalForm());
            }
            String policy = ossClient.generatePostPolicy(expiration, conditions);
            token.setPolicy(Base64.encode(policy));
            token.setSignature(ossClient.calculatePostSignature(policy, Date.from(now)));
        } catch (OSSException | ClientException ex) {
            ServiceException failure = new ServiceException("OSS 上传签名失败");
            failure.initCause(ex);
            throw failure;
        }
        return R.ok(token);
    }

    /**
     * 本地资源通用下载
     */
    @GetMapping("/download/resource")
    public void resourceDownload(String resource, HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        try {
            if (!FileUtils.checkAllowDownload(resource)) {
                throw new Exception(StringUtils.format("资源文件({})非法，不允许下载。 ", resource));
            }
            // 本地资源路径
            String localPath = RuoYiConfig.getProfile();
            // 数据库资源地址
            String downloadPath = localPath + FileUtils.stripPrefix(resource);
            // 下载名称
            String downloadName = StringUtils.substringAfterLast(downloadPath, "/");
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, downloadName);
            FileUtils.writeBytes(downloadPath, response.getOutputStream());
        } catch (Exception e) {
            log.error("下载文件失败", e);
        }
    }
}
