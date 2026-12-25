package com.ruoyi.system.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.crypto.digest.DigestUtil;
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
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.interf.IFileStorage;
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
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
    private IFileStorage storage;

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
        if (!storage.isConfigured()) {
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
        if (!storage.isConfigured()) {
            return new FileSyncVo().setConfigured(false);
        }
        FileAccessPojo access = references.access(new SysFileResource());
        String prefix = access.isManage() ? RESOURCE_PREFIX : RESOURCE_PREFIX + access.getUserId() + "/";
        var result = storage.list(prefix, continuationToken, LIST_BATCH);
        List<SysFileResource> files = new ArrayList<>();
        for (var item : result.getObjects()) {
            Matcher match = RESOURCE_OBJECT.matcher(item.getKey());
            if (!item.getKey().startsWith(prefix) || !match.matches() || !NumberUtil.isLong(match.group(1))
                    || item.getSize() <= 0 || item.getSize() > Constants.FILE_MAX_BYTES) {
                continue;
            }
            String name = match.group(3);
            String ext = FileUtil.extName(name).toLowerCase(Locale.ROOT);
            if (!ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext)) {
                continue;
            }
            files.add(new SysFileResource().setBucketName(storage.getBucket())
                    .setObjectKey(item.getKey()).setOwnerId(match.group(1)).setSourceKey(RESOURCE)
                    .setFileName(name).setExtension(ext).setFileSize(item.getSize())
                    .setUploadTime(LocalDateTime.ofInstant(item.getModified(), ZoneId.systemDefault())));
        }
        references.register(files);
        return new FileSyncVo().setConfigured(true)
                .setContinuationToken(result.getNext());
    }

    @Override
    public List<FileLinkVo> links(FileLinkDto request) {
        List<String> ids = request.getFileIds().stream().distinct().toList();
        List<SysFileResource> files = baseMapper.selectReadableFiles(ids, references.access(new SysFileResource()));
        SysFileResourceServiceImplFacility.checkAccess(ids.size(), files.size(), false);
        Date expiration = Date.from(Instant.now().plusSeconds(SIGNED_SECONDS));
        List<FileLinkVo> links = new ArrayList<>();
        for (SysFileResource file : files) {
            SysFileResourceServiceImplFacility.verifyObject(file, storage.isConfigured(), storage.getBucket());
            String disposition = (request.isPreview() ? "inline" : "attachment")
                    + "; filename*=UTF-8''" + URLUtil.encodeAll(file.getFileName());
            String type = request.isPreview() ? SysFileResourceServiceImplFacility.previewType(file.getExtension())
                    : MediaType.APPLICATION_OCTET_STREAM_VALUE;
            String url = storage.signRead(file.getObjectKey(), disposition, type, expiration);
            links.add(new FileLinkVo(file.getFileId(), url, expiration.getTime()));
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
        SysFileResourceServiceImplFacility.verifyObject(file, storage.isConfigured(), storage.getBucket());
        SysFileResourceServiceImplFacility.requireUpdated(removeById(fileId));
        storage.delete(file.getObjectKey());
    }

    @Override
    public FileUploadVo uploadToken(FileUploadDto fileUploadDto) {
        String source = fileUploadDto.getSourceKey();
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
        String fileName = fileUploadDto.getFileName();
        String ext = FileUtil.extName(fileName).toLowerCase(Locale.ROOT);
        SysFileResourceServiceImplFacility.checkUpload(source, fileName, ext);
        String userId = SecurityUtils.getUserId();
        // 浏览器重试只获得同一对象的签名，客户端不能直接指定对象键。移动端每次选择独立签名。
        String uploadId = fileUploadDto.getUploadId();
        String id = uploadId == null ? IdUtil.fastSimpleUUID() : DigestUtil.sha256Hex(userId + "/" + source
                + "/" + uploadId + "/" + fileUploadDto.getFileSize() + "/" + fileName).substring(0, 32);
        String prefix = avatar ? Constants.FILE_AVATAR_PREFIX : Constants.FILE_UPLOAD_PREFIX;
        String base = (resource ? RESOURCE_PREFIX : prefix) + userId + "/" + id;
        String key = avatar ? base + "." + ext : base + "/" + fileName;
        String publicKey = avatar ? key : base + "/" + URLUtil.encodeAll(fileName);
        String contentType = ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)
                ? "image/" + ("jpg".equals(ext) ? "jpeg" : ext) : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return storage.signUpload(key, contentType, fileUploadDto.getFileSize(), uploadId != null)
                .setKey(key).setUrl(resource ? null : storage.getResourceHost() + "/" + publicKey);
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
