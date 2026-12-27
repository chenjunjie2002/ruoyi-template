package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysFileResourceServiceImplFacility {
    public String uploadBase(String userId, String source, String uploadId, Long size, String fileName) {
        String id = uploadId == null ? IdUtil.fastSimpleUUID() : DigestUtil.sha256Hex(userId + "/" + source
                + "/" + uploadId + "/" + size + "/" + fileName).substring(0, FileConstants.UPLOAD_ID_LENGTH);
        String prefix = FileConstants.AVATAR.equals(source) ? Constants.FILE_AVATAR_PREFIX : Constants.FILE_UPLOAD_PREFIX;
        return (FileConstants.RESOURCE.equals(source) ? FileConstants.RESOURCE_PREFIX : prefix) + userId + "/" + id;
    }

    /** 不能将不完整的任务筛选退化为全量列表或按同名文件查询。 */
    public String taskObjectKey(FileQueryDto query, String userId) {
        String id = query.getUploadId();
        Long size = query.getUploadSize();
        String name = query.getUploadName();
        if (id == null && name == null && size == null) {
            return null;
        }
        if (StrUtil.isBlank(id) || StrUtil.isBlank(name) || size == null) {
            throw new ServiceException("上传任务信息不完整", HttpStatus.BAD_REQUEST);
        }
        return uploadBase(userId, FileConstants.RESOURCE, id, size, name) + "/" + name;
    }

    public void checkUpload(String source, String fileName, String ext) {
        boolean avatar = FileConstants.AVATAR.equals(source);
        if (!ReUtil.isMatch(FileConstants.FILE_NAME_PATTERN, fileName)
                || !ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext)
                || avatar && !MimeTypeUtils.getExtension(MimeTypeUtils.IMAGE_PNG).equals(ext)
                || FileConstants.NOTICE.equals(source) && !ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)) {
            throw new ServiceException("文件名称或格式不正确");
        }
    }

    public void checkDownload(String name, boolean resource) {
        if (!FileUtils.checkAllowDownload(name)) {
            String message = resource ? "资源文件({})非法，不允许下载。 " : "文件名称({})非法，不允许下载。 ";
            throw new ServiceException(StrUtil.format(message, name));
        }
    }

    public String previewType(String extension) {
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

    public void verifyObject(SysFileResource file, boolean configured, String bucket) {
        if (!configured) {
            throw new ServiceException("文件存储配置不完整");
        }
        boolean resource = FileConstants.RESOURCE.equals(file.getSourceKey());
        if (!file.getBucketName().equals(bucket)
                || !(resource ? FileConstants.RESOURCE_OBJECT : FileConstants.BUSINESS_OBJECT).matcher(file.getObjectKey()).matches()) {
            throw new ServiceException("该文件位于其他存储空间或路径无效");
        }
    }

    public void checkAccess(int requested, int available, boolean write) {
        if (requested != available) {
            throw new ServiceException(write ? "文件不存在或无权操作" : "文件不存在或无权访问");
        }
    }

    public void checkRename(SysFileResource file, String name, Integer version) {
        requireCurrentState(file.getTrashTime() == null && file.getVersion().equals(version));
        if (!file.getExtension().equalsIgnoreCase(FileUtil.extName(name)) || StrUtil.isBlank(FileUtil.mainName(name))) {
            throw new ServiceException("请输入文件名称并保留原扩展名");
        }
    }

    public void checkPurge(SysFileResource file) {
        if (file.getTrashTime() == null || file.getUploadTime() == null) {
            throw new ServiceException("只能彻底删除回收站内上传信息完整的文件");
        }
    }

    public void checkTrash(List<SysFileResource> files, boolean restore) {
        requireCurrentState(files.stream().allMatch((SysFileResource file) -> restore == (file.getTrashTime() != null)));
    }

    public void requireCurrentState(boolean current) {
        if (!current) {
            throw new ServiceException("文件状态已变更，请刷新后操作");
        }
    }

    public void requireUpdated(boolean updated) {
        if (!updated) {
            throw new ServiceException("文件已变更，请刷新后操作");
        }
    }

    public void requireUnused(boolean referenced) {
        if (referenced) {
            throw new ServiceException("文件已被业务引用，不能删除");
        }
    }

    public void checkResourceUpload(boolean upload, boolean list) {
        if (!upload || !list) {
            throw new ServiceException("没有文件上传权限");
        }
    }

    public void checkNoticeUpload(boolean add, boolean edit) {
        if (!add && !edit) {
            throw new ServiceException("没有公告图片上传权限");
        }
    }
}
