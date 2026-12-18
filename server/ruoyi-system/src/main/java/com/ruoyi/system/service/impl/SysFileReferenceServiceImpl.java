package com.ruoyi.system.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSErrorCode;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.interf.IOssConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import static com.ruoyi.common.constant.FileConstants.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.system.mapper.SysFileReferenceMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
@Service
public class SysFileReferenceServiceImpl extends ServiceImpl<SysFileReferenceMapper, SysFileReference> implements ISysFileReferenceService{

    @Override
public int batchInsertOrUpdate(List<SysFileReference> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    @Override
public int updateBatch(List<SysFileReference> list) {
return baseMapper.updateBatch(list);
}
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysFileReference> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    @Override
public int insertOnDuplicateUpdate(SysFileReference record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    @Override
public int insertOnDuplicateUpdateSelective(SysFileReference record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}

    @Autowired
    private SysFileResourceMapper resourceMapper;

    @Autowired
    private IOssConfig config;

    @Lazy
    @Autowired
    private OSS oss;

    @Override
    @DataScope(deptAlias = "u", userAlias = "u", permission = USER_QUERY)
    public FileAccessPojo access(SysFileResource scope) {
        boolean admin = SecurityUtils.isAdmin();
        return new FileAccessPojo()
                .setUserId(SecurityUtils.getUserId())
                .setManage(admin || SecurityUtils.hasPermi(MANAGE))
                .setReadUser(admin || SecurityUtils.hasPermi(USER_QUERY))
                .setReadNotice(admin || SecurityUtils.hasPermi(NOTICE_QUERY))
                .setDataScope((String) scope.getParams().get("dataScope"));
    }

    @Override
    @DataScope(deptAlias = "u", userAlias = "u", permission = USER_QUERY)
    public List<FileReferenceVo> references(SysFileResource scope, String fileId) {
        FileAccessPojo access = access(scope);
        if (resourceMapper.selectReadableFiles(List.of(fileId), access).isEmpty()) {
            throw new ServiceException("文件不存在或无权查看");
        }
        return baseMapper.selectReferences(fileId, access);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(List<SysFileResource> files) {
        if (files.isEmpty()) {
            return;
        }
        register(files, false, false);
    }

    private void register(List<SysFileResource> files, boolean checkImages, boolean avatar) {
        // 重复打开或并发刷新不改写已有资源，唯一索引兜底并发发现同一对象的情况。
        List<String> keys = files.stream().map(SysFileResource::getObjectKey).toList();
        Set<String> existing = new LambdaQueryChainWrapper<>(resourceMapper)
                .select(SysFileResource::getObjectKey)
                .eq(SysFileResource::getBucketName, files.get(0).getBucketName())
                .in(SysFileResource::getObjectKey, keys)
                .list().stream().map(SysFileResource::getObjectKey).collect(Collectors.toSet());
        List<SysFileResource> missing = files.stream().filter(f -> !existing.contains(f.getObjectKey()))
                .sorted(Comparator.comparing(SysFileResource::getObjectKey)).toList();
        // 已登记的公告图片可复用，重新提交头像时始终验证图片元数据。
        if (checkImages) {
            (avatar ? files : missing).forEach(this::checkImage);
        }
        if (!missing.isEmpty()) {
            resourceMapper.registerObjects(missing);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replace(String businessType, String businessId, String content) {
        if (content == null) {
            return;
        }
        release(businessType, List.of(businessId));
        link(businessType, Map.of(businessId, content), false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void release(String businessType, List<String> businessIds) {
        if (businessIds.isEmpty()) {
            return;
        }
        lambdaUpdate().eq(SysFileReference::getBusinessType, businessType)
                .in(SysFileReference::getBusinessId, businessIds.stream().map(String::valueOf).toList())
                .remove();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String registerHistoryPage(String type, String after) {
        if (AVATAR.equals(type)) {
            List<SysUser> users = baseMapper.selectAvatarPage(after, LIST_BATCH);
            if (!users.isEmpty()) {
                link(AVATAR, users.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getAvatar)), true);
            }
            return users.size() == LIST_BATCH ? users.get(users.size() - 1).getUserId() : null;
        }
        List<SysNotice> notices = baseMapper.selectNoticePage(after, LIST_BATCH);
        if (!notices.isEmpty()) {
            link(NOTICE, notices.stream().collect(Collectors.toMap(SysNotice::getNoticeId, SysNotice::getNoticeContent)), true);
        }
        return notices.size() == LIST_BATCH ? notices.get(notices.size() - 1).getNoticeId() : null;
    }

    private void link(String type, Map<String, String> records, boolean history) {
        if (!config.isConfigured()) {
            return;
        }
        String host = config.getResourceHost() + "/";
        String uploadHost = config.getUploadHost() + "/";
        Map<String, SysFileResource> files = new TreeMap<>();
        Map<String, Set<String>> references = new HashMap<>();
        records.forEach((id, text) -> {
            List<String> urls = AVATAR.equals(type) ? List.of(text) : ReUtil.findAllGroup1(IMAGE_URL, text);
            for (String url : urls) {
                String prefix = url.startsWith(host) ? host : uploadHost;
                if (!url.startsWith(prefix)) {
                    continue;
                }
                String path = StrUtil.subBefore(StrUtil.subBefore(url.substring(prefix.length()), "?", false), "#", false);
                String key = URLUtil.decode(path, StandardCharsets.UTF_8, false);
                Matcher match = BUSINESS_OBJECT.matcher(key);
                if (!match.matches() || !NumberUtil.isLong(match.group(2))) {
                    continue;
                }
                String owner = match.group(2);
                boolean avatar = key.startsWith(Constants.OSS_AVATAR_PREFIX);
                if (AVATAR.equals(type) && (!avatar || !owner.equals(id))) {
                    continue;
                }
                String name = match.group(4) != null ? match.group(4) : FileUtil.getName(key);
                String extension = FileUtil.extName(name).toLowerCase(Locale.ROOT);
                if (!ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, extension)) {
                    continue;
                }
                references.computeIfAbsent(key, ignored -> new HashSet<>()).add(id);
                files.computeIfAbsent(key, ignored -> new SysFileResource()
                        .setObjectKey(key).setFileName(avatar && !history ? AVATAR_NAME : name)
                        .setExtension(extension).setOwnerId(owner)
                        .setSourceKey(avatar ? AVATAR : NOTICE).setBucketName(config.getBucket()));
            }
        });
        if (files.isEmpty()) {
            if (!history && AVATAR.equals(type)) {
                throw new ServiceException("头像地址不正确");
            }
            return;
        }
        register(new ArrayList<>(files.values()), !history, AVATAR.equals(type));
        // 与回收及彻底删除申请同一行锁，避免在检查引用之后又新增关联。
        List<SysFileResource> stored = resourceMapper.lockObjects(config.getBucket(), new ArrayList<>(files.keySet()));
        if (stored.size() != files.size() || stored.stream().anyMatch(file -> file.getTrashTime() != null)) {
            throw new ServiceException("图片已移入回收站或已删除，请重新上传");
        }
        List<SysFileReference> links = new ArrayList<>();
        for (SysFileResource file : stored) {
            for (String id : references.get(file.getObjectKey())) {
                links.add(new SysFileReference().setFileId(file.getFileId()).setBusinessType(type)
                        .setBusinessId(String.valueOf(id)));
            }
        }
        baseMapper.linkObjects(links);
    }

    private void checkImage(SysFileResource file) {
        try {
            ObjectMetadata metadata = oss.getObjectMetadata(file.getBucketName(), file.getObjectKey());
            String type = metadata.getContentType();
            if (type == null || !StrUtil.startWithIgnoreCase(type, "image/")
                    || AVATAR.equals(file.getSourceKey()) && !MimeTypeUtils.IMAGE_PNG.equalsIgnoreCase(type)) {
                throw new ServiceException("文件格式不正确");
            }
            if (metadata.getContentLength() < 1 || metadata.getContentLength() > Constants.OSS_MAX_BYTES) {
                throw new ServiceException("图片文件大小不正确");
            }
            file.setFileSize(metadata.getContentLength())
                    .setUploadTime(LocalDateTime.ofInstant(metadata.getLastModified().toInstant(), ZoneId.systemDefault()));
        } catch (OSSException | ClientException ex) {
            if (ex instanceof OSSException error && OSSErrorCode.NO_SUCH_KEY.equals(error.getErrorCode())) {
                throw new ServiceException("图片文件不存在");
            }
            ServiceException failure = new ServiceException("图片文件校验失败");
            failure.initCause(ex);
            throw failure;
        }
    }
}

