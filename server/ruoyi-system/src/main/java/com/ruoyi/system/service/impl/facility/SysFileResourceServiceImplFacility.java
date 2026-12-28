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
import com.ruoyi.common.enums.FileSource;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import lombok.experimental.UtilityClass;

import java.util.List;

/** 构造上传对象键，校验文件访问、重命名和回收操作。 */
@UtilityClass
public class SysFileResourceServiceImplFacility {
    /**
     * 计算上传对象路径前缀。同一用户以相同任务参数重试时复用前缀。
     *
     * @param userId 上传人编号
     * @param source 上传来源
     * @param uploadId 上传任务编号，缺省时生成随机编号
     * @param size 原始文件字节数
     * @param fileName 上传时的原始文件名
     * @return 未追加文件名或头像扩展名的对象路径
     */
    public String uploadBase(String userId, String source, String uploadId, Long size, String fileName) {
        String id = uploadId == null ? IdUtil.fastSimpleUUID() : DigestUtil.sha256Hex(userId + "/" + source
                + "/" + uploadId + "/" + size + "/" + fileName).substring(0, FileConstants.UPLOAD_ID_LENGTH);
        String prefix = FileSource.AVATAR.getValue().equals(source) ? Constants.FILE_AVATAR_PREFIX : Constants.FILE_UPLOAD_PREFIX;
        return (FileSource.RESOURCE.getValue().equals(source) ? FileConstants.RESOURCE_PREFIX : prefix) + userId + "/" + id;
    }

    /**
     * 按完整上传任务条件定位资源文件，避免部分条件触发同名或全量查询。
     *
     * @param query 可包含任务编号、原始文件名和文件大小的筛选条件
     * @param userId 当前用户编号
     * @return 资源对象键，未传任何任务条件时返回 null
     * @throws ServiceException 上传任务条件不完整
     */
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
        return uploadBase(userId, FileSource.RESOURCE.getValue(), id, size, name) + "/" + name;
    }

    /**
     * 核对文件名和允许的扩展名，头像只接收 PNG，公告只接收图片。
     *
     * @param source 文件来源
     * @param fileName 原始文件名
     * @param ext 小写扩展名，不带点号
     * @throws ServiceException 文件名或格式不符合要求
     */
    public void checkUpload(String source, String fileName, String ext) {
        boolean avatar = FileSource.AVATAR.getValue().equals(source);
        if (!ReUtil.isMatch(FileConstants.FILE_NAME_PATTERN, fileName)
                || !ArrayUtil.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, ext)
                || avatar && !MimeTypeUtils.getExtension(MimeTypeUtils.IMAGE_PNG).equals(ext)
                || FileSource.NOTICE.getValue().equals(source) && !ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, ext)) {
            throw new ServiceException("文件名称或格式不正确");
        }
    }

    /**
     * 检查下载目标是否符合允许的文件规则。
     *
     * @param name 下载文件名或资源路径
     * @param resource 是否为本地资源下载
     * @throws ServiceException 文件名或路径不允许下载
     */
    public void checkDownload(String name, boolean resource) {
        if (!FileUtils.checkAllowDownload(name)) {
            String message = resource ? "资源文件({})非法，不允许下载。 " : "文件名称({})非法，不允许下载。 ";
            throw new ServiceException(StrUtil.format(message, name));
        }
    }

    /**
     * 按扩展名选择预览响应的媒体类型。
     *
     * @param extension 小写文件扩展名
     * @return 预览响应的 MIME 类型，Excel 使用二进制流
     * @throws ServiceException 文件格式不支持预览
     */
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

    /**
     * 核验存储配置、存储桶和当前文件来源对应的对象路径。
     *
     * @param file 已登记的资源文件
     * @param configured 当前存储是否已配置
     * @param bucket 当前存储桶名称
     * @throws ServiceException 存储未配置、存储桶不同或路径不合法
     */
    public void verifyObject(SysFileResource file, boolean configured, String bucket) {
        if (!configured) {
            throw new ServiceException("文件存储配置不完整");
        }
        boolean resource = FileSource.RESOURCE.getValue().equals(file.getSourceKey());
        if (!file.getBucketName().equals(bucket)
                || !(resource ? FileConstants.RESOURCE_OBJECT : FileConstants.BUSINESS_OBJECT).matcher(file.getObjectKey()).matches()) {
            throw new ServiceException("该文件位于其他存储空间或路径无效");
        }
    }

    /**
     * 核对请求数量和授权范围内的文件数量，防止批量操作遗漏无权访问的文件。
     *
     * @param requested 去重后的请求文件数
     * @param available 权限筛选后的文件数
     * @param write 是否为写操作，用于区分错误提示
     * @throws ServiceException 有文件缺失或无权访问
     */
    public void checkAccess(int requested, int available, boolean write) {
        if (requested != available) {
            throw new ServiceException(write ? "文件不存在或无权操作" : "文件不存在或无权访问");
        }
    }

    /**
     * 校验文件未回收、版本匹配且新名称保留原扩展名。
     *
     * @param file 锁定的文件记录
     * @param name 已去除首尾空白的新文件名
     * @param version 提交的原版本号
     * @throws ServiceException 状态或版本已变更，或文件名无效
     */
    public void checkRename(SysFileResource file, String name, Integer version) {
        requireCurrentState(file.getTrashTime() == null && file.getVersion().equals(version));
        if (!file.getExtension().equalsIgnoreCase(FileUtil.extName(name)) || StrUtil.isBlank(FileUtil.mainName(name))) {
            throw new ServiceException("请输入文件名称并保留原扩展名");
        }
    }

    /**
     * 核对彻底删除所需的回收状态和上传时间。
     *
     * @param file 待彻底删除的文件
     * @throws ServiceException 文件未回收或缺少上传时间
     */
    public void checkPurge(SysFileResource file) {
        if (file.getTrashTime() == null || file.getUploadTime() == null) {
            throw new ServiceException("只能彻底删除回收站内上传信息完整的文件");
        }
    }

    /**
     * 批量变更前逐项核对当前回收状态。
     *
     * @param files 已锁定的文件
     * @param restore true 表示恢复，false 表示移入回收站
     * @throws ServiceException 存在状态与请求不符的文件
     */
    public void checkTrash(List<SysFileResource> files, boolean restore) {
        requireCurrentState(files.stream().allMatch((SysFileResource file) -> restore == (file.getTrashTime() != null)));
    }

    /**
     * 确认当前文件状态符合操作前提。
     *
     * @param current 文件状态是否符合预期
     * @throws ServiceException 文件状态已变更，需要刷新
     */
    public void requireCurrentState(boolean current) {
        if (!current) {
            throw new ServiceException("文件状态已变更，请刷新后操作");
        }
    }

    /**
     * 确认按版本提交的文件更新成功。
     *
     * @param updated 是否更新了预期的记录
     * @throws ServiceException 文件已变更，需要刷新
     */
    public void requireUpdated(boolean updated) {
        if (!updated) {
            throw new ServiceException("文件已变更，请刷新后操作");
        }
    }

    /**
     * 删除文件前检查业务引用。
     *
     * @param referenced 是否仍有业务引用该文件
     * @throws ServiceException 文件仍被业务引用
     */
    public void requireUnused(boolean referenced) {
        if (referenced) {
            throw new ServiceException("文件已被业务引用，不能删除");
        }
    }

    /**
     * 要求同时具备文件上传和列表查询权限。
     *
     * @param upload 是否有上传权限
     * @param list 是否有列表查询权限
     * @throws ServiceException 缺少任一所需权限
     */
    public void checkResourceUpload(boolean upload, boolean list) {
        if (!upload || !list) {
            throw new ServiceException("没有文件上传权限");
        }
    }

    /**
     * 要求公告图片上传者具备新增或编辑公告的权限。
     *
     * @param add 是否有新增权限
     * @param edit 是否有编辑权限
     * @throws ServiceException 两项权限均未授予
     */
    public void checkNoticeUpload(boolean add, boolean edit) {
        if (!add && !edit) {
            throw new ServiceException("没有公告图片上传权限");
        }
    }
}
