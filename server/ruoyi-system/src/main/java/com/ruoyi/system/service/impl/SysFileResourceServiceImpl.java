package com.ruoyi.system.service.impl;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ListObjectsV2Request;
import com.aliyun.oss.model.ListObjectsV2Result;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.PolicyConditions;
import com.aliyun.oss.model.ResponseHeaderOverrides;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.dto.OssUploadDto;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.domain.vo.OssUploadVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.interf.IOssConfig;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.ISysFileResourceService;
import com.ruoyi.system.service.impl.facility.SysFileResourceServiceImplFacility;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;

import static com.ruoyi.common.constant.FileConstants.*;

@Service
public class SysFileResourceServiceImpl extends ServiceImpl<SysFileResourceMapper, SysFileResource> implements ISysFileResourceService{

    @Override
public int batchInsertOrUpdate(List<SysFileResource> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    @Override
public int updateBatch(List<SysFileResource> list) {
return baseMapper.updateBatch(list);
}
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysFileResource> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    @Override
public int insertOnDuplicateUpdate(SysFileResource record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    @Override
public int insertOnDuplicateUpdateSelective(SysFileResource record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}

    @Autowired
    private ISysFileReferenceService references;

    @Autowired
    private IOssConfig config;

    @Lazy
    @Autowired
    private OSS oss;

    @Override
    public TableDataInfo<FileItemVo> selectFiles(FileQueryDto query) {
        FileAccessPojo access = references.access(new SysFileResource());
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        List<FileItemVo> items = baseMapper.selectFiles(query, access);
        TableDataInfo<FileItemVo> page = new TableDataInfo<>(items, new PageInfo<>(items).getTotal());
        page.setCode(HttpStatus.SUCCESS);
        page.setMsg("查询成功");
        return page;
    }

    @Override
    @EventListener(ApplicationReadyEvent.class)
    public void registerHistory() {
        if (!config.isConfigured()) {
            return;
        }
        // 只分页读取本站已有业务记录。每批在引用服务的独立事务中完成，避免全程持有业务行锁。
        for (String type : List.of(AVATAR, NOTICE)) {
            String after = "";
            do {
                after = references.registerHistoryPage(type, after);
            } while (after != null);
        }
    }

    @Override
    public FileSyncVo sync(String continuationToken) {
        if (!config.isConfigured()) {
            return new FileSyncVo().setConfigured(false);
        }
        FileAccessPojo access = references.access(new SysFileResource());
        String prefix = access.isManage() ? RESOURCE_PREFIX : RESOURCE_PREFIX + access.getUserId() + "/";
        ListObjectsV2Request request = new ListObjectsV2Request(config.getBucket(), prefix);
        request.setMaxKeys(LIST_BATCH);
        if (StrUtil.isNotBlank(continuationToken)) {
            request.setContinuationToken(continuationToken);
        }
        ListObjectsV2Result result;
        try {
            result = oss.listObjectsV2(request);
        } catch (OSSException | ClientException ex) {
            ServiceException failure = new ServiceException("读取 OSS 文件目录失败");
            failure.initCause(ex);
            throw failure;
        }
        List<SysFileResource> files = new ArrayList<>();
        for (OSSObjectSummary item : result.getObjectSummaries()) {
            Matcher match = RESOURCE_OBJECT.matcher(item.getKey());
            if (!item.getKey().startsWith(prefix) || !match.matches() || !NumberUtil.isLong(match.group(1))
                    || item.getSize() <= 0 || item.getSize() > Constants.OSS_MAX_BYTES) {
                continue;
            }
            String name = match.group(3);
            String ext = FileUtil.extName(name).toLowerCase(Locale.ROOT);
            if (!ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext)) {
                continue;
            }
            files.add(new SysFileResource().setBucketName(config.getBucket())
                    .setObjectKey(item.getKey()).setOwnerId(match.group(1)).setSourceKey(RESOURCE)
                    .setFileName(name).setExtension(ext).setFileSize(item.getSize())
                    .setUploadTime(LocalDateTime.ofInstant(item.getLastModified().toInstant(), ZoneId.systemDefault())));
        }
        references.register(files);
        return new FileSyncVo().setConfigured(true)
                .setContinuationToken(result.isTruncated() ? result.getNextContinuationToken() : null);
    }

    @Override
    public List<FileLinkVo> links(FileLinkDto request) {
        List<String> ids = request.getFileIds().stream().distinct().toList();
        List<SysFileResource> files = baseMapper.selectReadableFiles(ids, references.access(new SysFileResource()));
        SysFileResourceServiceImplFacility.checkAccess(ids.size(), files.size(), false);
        Date expiration = Date.from(Instant.now().plusSeconds(SIGNED_SECONDS));
        List<FileLinkVo> links = new ArrayList<>();
        for (SysFileResource file : files) {
            SysFileResourceServiceImplFacility.verifyObject(file, config.isConfigured(), config.getBucket());
            GeneratePresignedUrlRequest sign = new GeneratePresignedUrlRequest(file.getBucketName(), file.getObjectKey());
            sign.setExpiration(expiration);
            ResponseHeaderOverrides headers = new ResponseHeaderOverrides();
            String disposition = request.isPreview() ? "inline" : "attachment";
            headers.setContentDisposition(disposition + "; filename*=UTF-8''" + URLUtil.encodeAll(file.getFileName()));
            headers.setCacheControl("private, no-store");
            headers.setContentType(request.isPreview() ? SysFileResourceServiceImplFacility.previewType(file.getExtension()) : "application/octet-stream");
            sign.setResponseHeaders(headers);
            try {
                links.add(new FileLinkVo(file.getFileId(), oss.generatePresignedUrl(sign).toExternalForm(), expiration.getTime()));
            } catch (OSSException | ClientException ex) {
                ServiceException failure = new ServiceException("生成文件访问地址失败");
                failure.initCause(ex);
                throw failure;
            }
        }
        return links;
    }

    private List<SysFileResource> lockFiles(List<String> ids) {
        List<SysFileResource> files = baseMapper.lockOwnedFiles(ids, references.access(new SysFileResource()));
        SysFileResourceServiceImplFacility.checkAccess(ids.size(), files.size(), true);
        return files;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rename(FileRenameDto request) {
        SysFileResource file = lockFiles(List.of(request.getFileId())).get(0);
        String name = request.getFileName().strip();
        SysFileResourceServiceImplFacility.checkRename(file, name, request.getVersion());
        boolean updated = updateById(new SysFileResource().setFileId(file.getFileId())
                .setFileName(name).setVersion(file.getVersion()));
        SysFileResourceServiceImplFacility.requireUpdated(updated);
    }

    private void requireUnused(List<String> ids) {
        boolean referenced = references.lambdaQuery().in(SysFileReference::getFileId, ids).exists();
        SysFileResourceServiceImplFacility.requireUnused(referenced);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeTrash(List<String> fileIds, boolean restore) {
        List<String> ids = fileIds.stream().distinct().sorted().toList();
        List<SysFileResource> files = lockFiles(ids);
        SysFileResourceServiceImplFacility.checkTrash(files, restore);
        if (!restore) {
            requireUnused(ids);
        }
        int count = baseMapper.update(new SysFileResource(), Wrappers.<SysFileResource>lambdaUpdate()
                .in(SysFileResource::getFileId, ids)
                .set(SysFileResource::getTrashTime, restore ? null : LocalDateTime.now())
                .setIncrBy(SysFileResource::getVersion, 1));
        SysFileResourceServiceImplFacility.requireCurrentState(count == ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purge(String fileId) {
        SysFileResource file = lockFiles(List.of(fileId)).get(0);
        SysFileResourceServiceImplFacility.checkPurge(file);
        requireUnused(List.of(fileId));
        SysFileResourceServiceImplFacility.verifyObject(file, config.isConfigured(), config.getBucket());
        SysFileResourceServiceImplFacility.requireUpdated(removeById(fileId));
        try {
            oss.deleteObject(file.getBucketName(), file.getObjectKey());
        } catch (OSSException | ClientException ex) {
            ServiceException failure = new ServiceException("删除 OSS 文件失败");
            failure.initCause(ex);
            throw failure;
        }
    }

    @Override
    public OssUploadVo uploadToken(OssUploadDto ossUploadDto) {
        String source = ossUploadDto.getSourceKey();
        boolean resource = RESOURCE.equals(source);
        boolean avatar = AVATAR.equals(source);
        if (!SecurityUtils.isAdmin()) {
            if (resource) {
                SysFileResourceServiceImplFacility.checkResourceUpload(SecurityUtils.hasPermi(UPLOAD), SecurityUtils.hasPermi(LIST));
            }
            if (NOTICE.equals(source)) {
                SysFileResourceServiceImplFacility.checkNoticeUpload(SecurityUtils.hasPermi(NOTICE_ADD), SecurityUtils.hasPermi(NOTICE_EDIT));
            }
        }
        String host = config.getUploadHost();
        String bucket = config.getBucket();
        String fileName = ossUploadDto.getFileName();
        String ext = FileUtil.extName(fileName).toLowerCase(Locale.ROOT);
        SysFileResourceServiceImplFacility.checkUpload(source, fileName, ext);
        String userId = SecurityUtils.getUserId();
        // 浏览器重试只获得同一对象的签名，客户端不能直接指定对象键。移动端每次选择独立签名。
        String uploadId = ossUploadDto.getUploadId();
        String id = uploadId == null ? IdUtil.fastSimpleUUID() : DigestUtil.sha256Hex(userId + "/" + source
                + "/" + uploadId + "/" + ossUploadDto.getFileSize() + "/" + fileName).substring(0, 32);
        String prefix = avatar ? Constants.OSS_AVATAR_PREFIX : Constants.OSS_UPLOAD_PREFIX;
        String base = (resource ? RESOURCE_PREFIX : prefix) + userId + "/" + id;
        String key = avatar ? base + "." + ext : base + "/" + fileName;
        String publicKey = avatar ? key : base + "/" + URLUtil.encodeAll(fileName);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(now);
        String date = timestamp.substring(0, 8);
        String region = config.getRegion();
        String contentType = ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)
                ? "image/" + ("jpg".equals(ext) ? "jpeg" : ext) : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        OssUploadVo token = new OssUploadVo()
                .setHost(host)
                .setUrl(resource ? null : config.getResourceHost() + "/" + publicKey)
                .setKey(key)
                .setSignatureVersion("OSS4-HMAC-SHA256")
                .setCredential(config.getAccessKeyId() + "/" + date + "/" + region + "/oss/aliyun_v4_request")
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
                token.setProbeUrl(oss.generatePresignedUrl(probe).toExternalForm());
            }
            String policy = oss.generatePostPolicy(expiration, conditions);
            token.setPolicy(Base64.encode(policy));
            token.setSignature(oss.calculatePostSignature(policy, Date.from(now)));
        } catch (OSSException | ClientException ex) {
            ServiceException failure = new ServiceException("OSS 上传签名失败");
            failure.initCause(ex);
            throw failure;
        }
        return token;
    }

    @Override
    public void download(CommonDownloadDto commonDownloadDto, HttpServletResponse response) {
        String fileName = commonDownloadDto.getFileName();
        SysFileResourceServiceImplFacility.checkDownload(fileName, false);
        String name = System.currentTimeMillis() + fileName.substring(fileName.indexOf('_') + 1);
        String filePath = RuoYiConfig.getDownloadPath() + fileName;
        writeDownload(response, name, filePath);
        if (commonDownloadDto.isDelete()) {
            FileUtils.deleteFile(filePath);
        }
    }

    @Override
    public void downloadResource(CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response) {
        String resource = commonResourceDownloadDto.getResource();
        SysFileResourceServiceImplFacility.checkDownload(resource, true);
        String path = RuoYiConfig.getProfile() + FileUtils.stripPrefix(resource);
        writeDownload(response, FileUtil.getName(path), path);
    }

    private void writeDownload(HttpServletResponse response, String name, String path) {
        try {
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, name);
            FileUtils.writeBytes(path, response.getOutputStream());
        } catch (IOException e) {
            ServiceException failure = new ServiceException("下载文件失败");
            failure.initCause(e);
            throw failure;
        }
    }
}
