package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.URLUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.FileSource;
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

/** 管理文件上传、访问授权、目录同步和回收站。 */
@Service
public class SysFileResourceServiceImpl extends ServiceImpl<SysFileResourceMapper, SysFileResource> implements ISysFileResourceService {

    /**
     * 批量插入文件资源，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysFileResource> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除文件资源，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的文件资源主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新文件资源，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysFileResource> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增文件资源，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysFileResource> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入文件资源，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的文件资源
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysFileResource record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入文件资源，遇到重复键时更新相应字段。
     *
     * @param record 待写入的文件资源，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysFileResource record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Autowired
    private ISysFileReferenceService references;

    @Autowired
    private IFileStorage storage;

    /**
     * 根据文件权限和筛选条件分页查询文件，支持定位当前用户的上传任务。
     *
     * @param query 文件筛选条件及分页参数
     * @return 包含引用计数和管理权限的文件分页结果
     */
    @Override
    public PageRes<FileItemVo> selectFiles(FileQueryDto query) {
        FileAccessPojo access = references.access(new FileAccessPojo());
        access.setUploadObjectKey(SysFileResourceServiceImplFacility.taskObjectKey(query, access.getUserId()));
        IPage<FileItemVo> page = query.toPage();
        return PageRes.from(page.setRecords(baseMapper.selectFiles(query, access, page)));
    }

    /**
     * 按访问权限扫描一页资源目录，过滤不合规对象并登记新文件。
     *
     * @param continuationToken 上一页返回的分页令牌，首次查询可为空
     * @return 对象存储配置状态及下一页令牌
     */
    @Override
    public FileSyncVo sync(String continuationToken) {
        if (!storage.isConfigured()) {
            return new FileSyncVo().setConfigured(false);
        }
        FileAccessPojo access = references.access(new FileAccessPojo());
        String prefix = access.isManage() ? RESOURCE_PREFIX : RESOURCE_PREFIX + access.getUserId() + "/";
        FilePagePojo result = storage.list(prefix, continuationToken, LIST_BATCH);
        List<SysFileResource> files = new ArrayList<SysFileResource>();
        for (FilePagePojo.Entry item : result.getObjects()) {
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
                    .setObjectKey(item.getKey()).setSysUserId(match.group(1)).setSourceKey(FileSource.RESOURCE.getValue())
                    .setFileName(name).setExtension(ext).setFileSize(item.getSize())
                    .setUploadTime(LocalDateTime.ofInstant(item.getModified(), ZoneId.systemDefault())));
        }
        references.register(files);
        return new FileSyncVo().setConfigured(true)
                .setContinuationToken(result.getNext());
    }

    /**
     * 校验所有文件可读后，按预览或下载方式批量生成限时链接。
     *
     * @param request 文件编号集合及预览标记
     * @return 按文件编号去重后的签名链接列表
     */
    @Override
    public List<FileLinkVo> links(FileLinkDto request) {
        List<String> ids = request.getFileIds().stream().distinct().toList();
        List<SysFileResource> files = baseMapper.selectReadableFiles(ids, references.access(new FileAccessPojo()));
        SysFileResourceServiceImplFacility.checkAccess(ids.size(), files.size(), false);
        Date expiration = Date.from(Instant.now().plusSeconds(SIGNED_SECONDS));
        List<FileLinkVo> links = new ArrayList<FileLinkVo>();
        for (SysFileResource file : files) {
            SysFileResourceServiceImplFacility.verifyObject(file, storage.isConfigured(), storage.getBucket());
            String disposition = (request.isPreview() ? "inline" : "attachment")
                    + "; filename*=UTF-8''" + URLUtil.encodeAll(file.getFileName());
            String type = request.isPreview() ? SysFileResourceServiceImplFacility.previewType(file.getExtension())
                    : MediaType.APPLICATION_OCTET_STREAM_VALUE;
            links.add(storage.signRead(file.getObjectKey(), disposition, type, expiration)
                    .setFileId(file.getId()).setExpiresAt(expiration.getTime()));
        }
        return links;
    }

    /**
     * 锁定当前用户可管理的文件并核对请求是否全部命中。
     *
     * @param ids 去重后的文件编号列表
     * @return 已锁定的文件资源
     */
    private List<SysFileResource> lockFiles(List<String> ids) {
        List<SysFileResource> files = baseMapper.lockOwnedFiles(ids, references.access(new FileAccessPojo()));
        SysFileResourceServiceImplFacility.checkAccess(ids.size(), files.size(), true);
        return files;
    }

    /**
     * 校验管理权限、文件名和版本后修改展示名称，保留原存储对象键。
     *
     * @param request 文件编号、目标名称和原版本号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rename(FileRenameDto request) {
        SysFileResource file = lockFiles(List.of(request.getFileId())).get(0);
        String name = request.getFileName().strip();
        SysFileResourceServiceImplFacility.checkRename(file, name, request.getVersion());
        SysFileResource patch = new SysFileResource().setId(file.getId()).setFileName(name);
        patch.setVersion(file.getVersion());
        boolean updated = updateById(patch);
        SysFileResourceServiceImplFacility.requireUpdated(updated);
    }

    /**
     * 确认所有待回收或清理的文件均无有效业务引用。
     *
     * @param ids 待检查的文件编号列表
     */
    private void requireUnused(List<String> ids) {
        boolean referenced = references.lambdaQuery().in(SysFileReference::getSysFileResourceId, ids).exists();
        SysFileResourceServiceImplFacility.requireUnused(referenced);
    }

    /**
     * 批量移入回收站或恢复文件，移入前要求全部文件均无有效引用。
     *
     * @param fileIds 待处理的文件编号列表
     * @param restore 为 true 时恢复文件，为 false 时移入回收站
     */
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
                .in(SysFileResource::getId, ids)
                .set(SysFileResource::getTrashTime, restore ? null : LocalDateTime.now())
                .setIncrBy(SysFileResource::getVersion, 1));
        SysFileResourceServiceImplFacility.requireCurrentState(count == ids.size());
    }

    /**
     * 彻底清理回收站中未被引用的文件，逻辑删除资源记录并移除存储对象。
     *
     * @param fileId 待清理的文件编号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purge(String fileId) {
        SysFileResource file = lockFiles(List.of(fileId)).get(0);
        SysFileResourceServiceImplFacility.checkPurge(file);
        requireUnused(List.of(fileId));
        SysFileResourceServiceImplFacility.verifyObject(file, storage.isConfigured(), storage.getBucket());
        int count = baseMapper.update(new SysFileResource(), Wrappers.<SysFileResource>lambdaUpdate()
                .eq(SysFileResource::getId, fileId)
                .eq(SysFileResource::getVersion, file.getVersion())
                .set(SysFileResource::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysFileResource::getVersion, 1));
        SysFileResourceServiceImplFacility.requireUpdated(count == 1);
        storage.delete(file.getObjectKey());
    }

    /**
     * 校验上传来源、权限和文件信息，由服务端生成对象键及上传签名。
     *
     * @param fileUploadDto 上传来源、文件名、字节数和可选的上传任务编号
     * @return 带对象键的上传凭证，业务图片还包含访问地址
     */
    @Override
    public FileUploadVo uploadToken(FileUploadDto fileUploadDto) {
        String source = fileUploadDto.getSourceKey();
        boolean resource = FileSource.RESOURCE.getValue().equals(source);
        boolean avatar = FileSource.AVATAR.getValue().equals(source);
        if (!SecurityUtils.isAdmin()) {
            if (resource) {
                SysFileResourceServiceImplFacility.checkResourceUpload(SecurityUtils.hasPermi(UPLOAD), SecurityUtils.hasPermi(LIST));
            }
            if (FileSource.NOTICE.getValue().equals(source)) {
                SysFileResourceServiceImplFacility.checkNoticeUpload(SecurityUtils.hasPermi(NOTICE_ADD), SecurityUtils.hasPermi(NOTICE_EDIT));
            }
        }
        String fileName = fileUploadDto.getFileName();
        String ext = FileUtil.extName(fileName).toLowerCase(Locale.ROOT);
        SysFileResourceServiceImplFacility.checkUpload(source, fileName, ext);
        String userId = SecurityUtils.getUserId();
        // 浏览器重试只获得同一对象的签名，客户端不能直接指定对象键。移动端每次选择独立签名。
        String uploadId = fileUploadDto.getUploadId();
        String base = SysFileResourceServiceImplFacility.uploadBase(userId, source, uploadId,
                fileUploadDto.getFileSize(), fileName);
        String key = avatar ? base + "." + ext : base + "/" + fileName;
        String publicKey = avatar ? key : base + "/" + URLUtil.encodeAll(fileName);
        String contentType = ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)
                ? "image/" + ("jpg".equals(ext) ? "jpeg" : ext) : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return storage.signUpload(key, contentType, fileUploadDto.getFileSize(), uploadId != null)
                .setKey(key).setUrl(resource ? null : storage.getResourceHost() + "/" + publicKey);
    }

    /**
     * 校验文件名后输出本地下载目录中的文件，并按请求决定是否删除源文件。
     *
     * @param commonDownloadDto 下载文件名及完成后删除标记
     * @param response 接收附件内容的 HTTP 响应
     */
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

    /**
     * 校验资源路径后从本地资源目录下载文件。
     *
     * @param commonResourceDownloadDto 带资源前缀的文件路径
     * @param response 接收附件内容的 HTTP 响应
     */
    @Override
    public void downloadResource(CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response) {
        String resource = commonResourceDownloadDto.getResource();
        SysFileResourceServiceImplFacility.checkDownload(resource, true);
        String path = RuoYiConfig.getProfile() + FileUtils.stripPrefix(resource);
        writeDownload(response, FileUtil.getName(path), path);
    }

    /**
     * 设置附件响应头并将本地文件写入响应流。
     *
     * @param response 接收文件内容的 HTTP 响应
     * @param name 浏览器保存附件时使用的名称
     * @param path 本地源文件路径
     * @throws ServiceException 读取文件或写入下载响应失败
     */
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
