package com.ruoyi.system.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ListObjectsV2Request;
import com.aliyun.oss.model.ListObjectsV2Result;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.ResponseHeaderOverrides;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.interf.IOssConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.system.service.ISysFileReferenceService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;

import static com.ruoyi.common.constant.FileConstants.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import com.ruoyi.system.service.ISysFileResourceService;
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
            long after = 0;
            do {
                after = references.registerHistoryPage(type, after);
            } while (after > 0);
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
                    .setObjectKey(item.getKey()).setOwnerId(Long.valueOf(match.group(1))).setSourceKey(RESOURCE)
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
        if (files.size() != ids.size()) {
            throw new ServiceException("文件不存在或无权访问");
        }
        Date expiration = Date.from(Instant.now().plusSeconds(SIGNED_SECONDS));
        List<FileLinkVo> links = new ArrayList<>();
        for (SysFileResource file : files) {
            verifyObject(file);
            GeneratePresignedUrlRequest sign = new GeneratePresignedUrlRequest(file.getBucketName(), file.getObjectKey());
            sign.setExpiration(expiration);
            ResponseHeaderOverrides headers = new ResponseHeaderOverrides();
            String disposition = request.isPreview() ? "inline" : "attachment";
            headers.setContentDisposition(disposition + "; filename*=UTF-8''" + URLUtil.encodeAll(file.getFileName()));
            headers.setCacheControl("private, no-store");
            headers.setContentType(request.isPreview() ? previewType(file.getExtension()) : "application/octet-stream");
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

    private String previewType(String extension) {
        if (ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, extension)) {
            return "image/" + ("jpg".equals(extension) ? "jpeg" : extension);
        }
        return switch (extension) {
            case "pdf" -> "application/pdf";
            case "mp4" -> "video/mp4";
            case "avi" -> "video/x-msvideo";
            case "rmvb" -> "application/vnd.rn-realmedia-vbr";
            case "xlsx", "xls" -> "application/octet-stream";
            default -> throw new ServiceException("该格式不支持预览");
        };
    }

    private void verifyObject(SysFileResource file) {
        if (!config.isConfigured()) {
            throw new ServiceException("OSS 配置不完整");
        }
        boolean resource = RESOURCE.equals(file.getSourceKey());
        if (!file.getBucketName().equals(config.getBucket())
                || !(resource ? RESOURCE_OBJECT : BUSINESS_OBJECT).matcher(file.getObjectKey()).matches()) {
            throw new ServiceException("文件不属于当前存储桶");
        }
    }

    private List<SysFileResource> lockFiles(List<String> ids) {
        List<SysFileResource> files = baseMapper.lockOwnedFiles(ids, references.access(new SysFileResource()));
        if (files.size() != ids.size()) {
            throw new ServiceException("文件不存在或无权操作");
        }
        return files;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rename(FileRenameDto request) {
        SysFileResource file = lockFiles(List.of(request.getFileId())).get(0);
        String name = request.getFileName().strip();
        if (file.getTrashTime() != null || !file.getVersion().equals(request.getVersion())) {
            throw new ServiceException("文件状态已变更，请刷新后操作");
        }
        if (!file.getExtension().equalsIgnoreCase(FileUtil.extName(name)) || StrUtil.isBlank(FileUtil.mainName(name))) {
            throw new ServiceException("请输入文件名称并保留原扩展名");
        }
        if (!updateById(new SysFileResource().setFileId(file.getFileId()).setFileName(name).setVersion(file.getVersion()))) {
            throw new ServiceException("文件已变更，请刷新后操作");
        }
    }

    private void requireUnused(List<String> ids) {
        if (references.lambdaQuery().in(SysFileReference::getFileId, ids).exists()) {
            throw new ServiceException("文件已被业务引用，不能删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeTrash(List<String> fileIds, boolean restore) {
        List<String> ids = fileIds.stream().distinct().sorted().toList();
        List<SysFileResource> files = lockFiles(ids);
        if (files.stream().anyMatch(file -> restore != (file.getTrashTime() != null))) {
            throw new ServiceException("文件状态已变更，请刷新后操作");
        }
        if (!restore) {
            requireUnused(ids);
        }
        int count = baseMapper.update(new SysFileResource(), Wrappers.<SysFileResource>lambdaUpdate()
                .in(SysFileResource::getFileId, ids)
                .set(SysFileResource::getTrashTime, restore ? null : LocalDateTime.now())
                .setIncrBy(SysFileResource::getVersion, 1));
        if (count != ids.size()) {
            throw new ServiceException("文件状态已变更，请刷新后操作");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purge(String fileId) {
        SysFileResource file = lockFiles(List.of(fileId)).get(0);
        if (file.getTrashTime() == null || file.getUploadTime() == null) {
            throw new ServiceException("只能彻底删除回收站内非历史文件");
        }
        requireUnused(List.of(fileId));
        verifyObject(file);
        if (!removeById(fileId)) {
            throw new ServiceException("文件已变更，请刷新后操作");
        }
        try {
            oss.deleteObject(file.getBucketName(), file.getObjectKey());
        } catch (OSSException | ClientException ex) {
            ServiceException failure = new ServiceException("删除 OSS 文件失败");
            failure.initCause(ex);
            throw failure;
        }
    }
}

