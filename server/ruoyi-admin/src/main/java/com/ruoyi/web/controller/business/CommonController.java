package com.ruoyi.web.controller.business;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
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
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.system.domain.dto.OssUploadDto;
import com.ruoyi.system.domain.vo.OssUploadVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通用请求处理
 *
 * @author ruoyi
 */
@Log4j2
@RestController
@RequestMapping("/common")
public class CommonController
{
    @Autowired
    private ServerConfig serverConfig;

    @Lazy
    @Autowired
    private OSS ossClient;

    /**
     * 通用下载请求
     *
     * @param fileName 文件名称
     * @param delete 是否删除
     */
    @GetMapping("/download")
    public void fileDownload(String fileName, Boolean delete, HttpServletResponse response, HttpServletRequest request)
    {
        try
        {
            if (!FileUtils.checkAllowDownload(fileName))
            {
                throw new Exception(StringUtils.format("文件名称({})非法，不允许下载。 ", fileName));
            }
            String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);
            String filePath = RuoYiConfig.getDownloadPath() + fileName;

            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, realFileName);
            FileUtils.writeBytes(filePath, response.getOutputStream());
            if (delete)
            {
                FileUtils.deleteFile(filePath);
            }
        }
        catch (Exception e)
        {
            log.error("下载文件失败", e);
        }
    }

    /** 每次只签发一个当前用户的对象，文件内容不经过应用服务器。 */
    @PostMapping("/uploadToken")
    public R<OssUploadVo> uploadToken(@Valid @RequestBody OssUploadDto ossUploadDto)
    {
        String host = serverConfig.getUploadHost();
        boolean avatar = ossUploadDto.getAvatar();
        String ext = FileUtil.extName(ossUploadDto.getFileName()).toLowerCase(Locale.ROOT);
        if (avatar ? !MimeTypeUtils.getExtension(MimeTypeUtils.IMAGE_PNG).equals(ext)
                : !ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext))
        {
            throw new ServiceException("文件格式不正确");
        }
        String prefix = avatar ? Constants.OSS_AVATAR_PREFIX : Constants.OSS_UPLOAD_PREFIX;
        String key = prefix + SecurityUtils.getUserId() + "/" + IdUtil.fastSimpleUUID() + "." + ext;
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(now);
        String date = timestamp.substring(0, 8);
        String region = serverConfig.getRegion();
        String contentType = ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)
                ? "image/" + ("jpg".equals(ext) ? "jpeg" : ext) : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        OssUploadVo token = new OssUploadVo()
                .setHost(host)
                .setUrl(serverConfig.getResourceHost() + "/" + key)
                .setKey(key)
                .setSignatureVersion("OSS4-HMAC-SHA256")
                .setCredential(serverConfig.getAccessKeyId() + "/" + date + "/" + region + "/oss/aliyun_v4_request")
                .setOssDate(timestamp)
                .setSuccessActionStatus(String.valueOf(HttpStatus.SUCCESS))
                .setContentType(contentType)
                .setForbidOverwrite("true");

        PolicyConditions conditions = new PolicyConditions();
        conditions.addConditionItem("bucket", serverConfig.getBucket());
        conditions.addConditionItem(PolicyConditions.COND_CONTENT_LENGTH_RANGE, 1, Constants.OSS_MAX_BYTES);
        conditions.addConditionItem(PolicyConditions.COND_KEY, token.getKey());
        conditions.addConditionItem("x-oss-signature-version", token.getSignatureVersion());
        conditions.addConditionItem("x-oss-credential", token.getCredential());
        conditions.addConditionItem("x-oss-date", token.getOssDate());
        conditions.addConditionItem(PolicyConditions.COND_SUCCESS_ACTION_STATUS, token.getSuccessActionStatus());
        conditions.addConditionItem("content-type", token.getContentType());
        try
        {
            Date expiration = Date.from(now.plusSeconds(Constants.OSS_POLICY_SECONDS));
            String policy = ossClient.generatePostPolicy(expiration, conditions);
            token.setPolicy(Base64.encode(policy));
            token.setSignature(ossClient.calculatePostSignature(policy, Date.from(now)));
        }
        catch (OSSException | ClientException ex)
        {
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
            throws Exception
    {
        try
        {
            if (!FileUtils.checkAllowDownload(resource))
            {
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
        }
        catch (Exception e)
        {
            log.error("下载文件失败", e);
        }
    }
}
