package com.ruoyi.system.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.common.interf.IFileStorage;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.system.mapper.SysFileReferenceMapper;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.impl.facility.SysFileReferenceServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.FileConstants.*;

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
    private IFileStorage storage;

    @Override
    @DataScope(permission = USER_QUERY)
    public FileAccessPojo access(FileAccessPojo accessScope) {
        boolean admin = SecurityUtils.isAdmin();
        return accessScope
                .setBucketName(storage.getBucket())
                .setUserId(SecurityUtils.getUserId())
                .setManage(admin || SecurityUtils.hasPermi(MANAGE))
                .setReadUser(admin || SecurityUtils.hasPermi(USER_QUERY))
                .setReadNotice(admin || SecurityUtils.hasPermi(NOTICE_QUERY));
    }

    @Override
    @DataScope(permission = USER_QUERY)
    public List<FileReferenceVo> references(FileAccessPojo accessScope, String fileId) {
        FileAccessPojo access = access(accessScope);
        List<SysFileResource> files = resourceMapper.selectReadableFiles(List.of(fileId), access);
        SysFileReferenceServiceImplFacility.requireReadable(files);
        return baseMapper.selectReferences(fileId, access);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(List<SysFileResource> files) {
        if (files.isEmpty()) {
            return;
        }
        register(files, RESOURCE);
    }

    private void register(List<SysFileResource> files, String source) {
        // 重复打开或并发刷新不改写已有资源，唯一索引兜底并发发现同一对象的情况。
        List<String> keys = files.stream().map(SysFileResource::getObjectKey).toList();
        Set<String> existing = new LambdaQueryChainWrapper<SysFileResource>(resourceMapper)
                .select(SysFileResource::getObjectKey)
                .eq(SysFileResource::getBucketName, files.get(0).getBucketName())
                .in(SysFileResource::getObjectKey, keys)
                .list().stream().map(SysFileResource::getObjectKey).collect(Collectors.toSet());
        List<SysFileResource> missing = files.stream().filter((SysFileResource f) -> !existing.contains(f.getObjectKey()))
                .sorted(Comparator.comparing(SysFileResource::getObjectKey)).toList();
        // 已登记的公告图片可复用，重新提交头像时始终验证图片元数据。
        if (AVATAR.equals(source) || NOTICE.equals(source)) {
            (AVATAR.equals(source) ? files : missing).forEach(this::loadImageMetadata);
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
        link(businessType, businessId, content);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void release(String businessType, List<String> businessIds) {
        if (businessIds.isEmpty()) {
            return;
        }
        // 解除关系允许重复调用。仅为当前有效的引用递增版本并填充修改信息。
        baseMapper.update(new SysFileReference(), Wrappers.<SysFileReference>lambdaUpdate()
                .eq(SysFileReference::getBusinessType, businessType)
                .in(SysFileReference::getBusinessId, businessIds)
                .set(SysFileReference::getDelFlag, Constants.DELETED)
                .setIncrBy(SysFileReference::getVersion, 1));
    }

    private void link(String type, String id, String content) {
        if (!storage.isConfigured()) {
            return;
        }
        String host = storage.getResourceHost() + "/";
        String uploadHost = storage.getUploadHost() + "/";
        Map<String, SysFileResource> files = new TreeMap<String, SysFileResource>();
        List<String> urls = AVATAR.equals(type) ? List.of(content) : ReUtil.findAllGroup1(IMAGE_URL, content);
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
            boolean avatar = key.startsWith(Constants.FILE_AVATAR_PREFIX);
            if (AVATAR.equals(type) && (!avatar || !owner.equals(id))) {
                continue;
            }
            String name = match.group(4) != null ? match.group(4) : FileUtil.getName(key);
            String extension = FileUtil.extName(name).toLowerCase(Locale.ROOT);
            if (!ArrayUtil.contains(MimeTypeUtils.IMAGE_EXTENSION, extension)) {
                continue;
            }
            files.computeIfAbsent(key, (String ignored) -> new SysFileResource()
                    .setObjectKey(key).setFileName(avatar ? AVATAR_NAME : name)
                    .setExtension(extension).setSysUserId(owner)
                    .setSourceKey(avatar ? AVATAR : NOTICE).setBucketName(storage.getBucket()));
        }
        SysFileReferenceServiceImplFacility.checkAvatar(type, files.isEmpty());
        if (files.isEmpty()) {
            return;
        }
        register(new ArrayList<SysFileResource>(files.values()), type);
        // 与回收及彻底删除申请同一行锁，避免在检查引用之后又新增关联。
        List<SysFileResource> stored = resourceMapper.lockObjects(storage.getBucket(), new ArrayList<String>(files.keySet()));
        SysFileReferenceServiceImplFacility.checkStored(files.size(), stored);
        List<SysFileReference> links = stored.stream().map((SysFileResource file) -> new SysFileReference().setSysFileResourceId(file.getId())
                .setBusinessType(type).setBusinessId(id)).toList();
        baseMapper.linkObjects(links);
    }

    private void loadImageMetadata(SysFileResource file) {
        FilePagePojo.Entry metadata = storage.metadata(file.getObjectKey());
        SysFileReferenceServiceImplFacility.checkImage(file.getSourceKey(), metadata.getContentType(), metadata.getSize());
        file.setFileSize(metadata.getSize())
                .setUploadTime(LocalDateTime.ofInstant(metadata.getModified(), ZoneId.systemDefault()));
    }
}

