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
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.FileBusinessType;
import com.ruoyi.common.enums.FileSource;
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

/** 登记文件资源，维护头像和通知公告的文件引用。 */
@Service
public class SysFileReferenceServiceImpl extends ServiceImpl<SysFileReferenceMapper, SysFileReference> implements ISysFileReferenceService{

    /**
     * 批量插入文件引用，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
public int batchInsertOrUpdate(List<SysFileReference> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    /**
     * 按主键批量物理删除文件引用，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的文件引用主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    /**
     * 按主键批量更新文件引用，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int updateBatch(List<SysFileReference> list) {
return baseMapper.updateBatch(list);
}
    /**
     * 批量新增文件引用，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysFileReference> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    /**
     * 插入文件引用，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的文件引用
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdate(SysFileReference record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    /**
     * 仅使用有值的字段插入文件引用，遇到重复键时更新相应字段。
     *
     * @param record 待写入的文件引用，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdateSelective(SysFileReference record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}

    @Autowired
    private SysFileResourceMapper resourceMapper;

    @Autowired
    private IFileStorage storage;

    /**
     * 将当前存储桶、用户身份、管理权限及业务读取权限写入文件访问条件。
     *
     * @param accessScope 服务端构建的文件访问范围
     * @return 补全当前用户权限的访问条件
     */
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

    /**
     * 校验文件可读性后查询当前用户有权查看的业务引用。
     *
     * @param accessScope 服务端构建的文件访问范围
     * @param fileId 文件资源编号
     * @return 可见的头像和公告等引用明细
     */
    @Override
    @DataScope(permission = USER_QUERY)
    public List<FileReferenceVo> references(FileAccessPojo accessScope, String fileId) {
        FileAccessPojo access = access(accessScope);
        List<SysFileResource> files = resourceMapper.selectReadableFiles(List.of(fileId), access);
        SysFileReferenceServiceImplFacility.requireReadable(files);
        return baseMapper.selectReferences(fileId, access);
    }

    /**
     * 登记资源目录中发现的新对象，保留已有资源信息。
     *
     * @param files 同一存储桶内待登记的资源列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(List<SysFileResource> files) {
        if (files.isEmpty()) {
            return;
        }
        register(files, FileSource.RESOURCE.getValue());
    }

    /**
     * 按对象键去重后登记新资源，头像始终校验元数据，公告仅校验新图片。
     *
     * @param files 同一存储桶内的非空资源列表
     * @param source 资源来源标识
     */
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
        if (FileSource.AVATAR.getValue().equals(source) || FileSource.NOTICE.getValue().equals(source)) {
            (FileSource.AVATAR.getValue().equals(source) ? files : missing).forEach(this::loadImageMetadata);
        }
        if (!missing.isEmpty()) {
            resourceMapper.registerObjects(missing);
        }
    }

    /**
     * 替换业务对象的全部文件引用，未传内容时保留原引用。
     *
     * @param businessType 业务类型标识
     * @param businessId 业务对象编号
     * @param content 头像地址或公告正文，传 null 时不处理
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replace(String businessType, String businessId, String content) {
        if (content == null) {
            return;
        }
        release(businessType, List.of(businessId));
        link(businessType, businessId, content);
    }

    /**
     * 批量解除业务对象的有效文件引用，重复调用不影响已解除的记录。
     *
     * @param businessType 业务类型标识
     * @param businessIds 待解除引用的业务对象编号列表
     */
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
                .set(SysFileReference::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysFileReference::getVersion, 1));
    }

    /**
     * 从头像地址或公告正文中提取本存储桶的图片，校验后建立文件引用。
     *
     * @param type 业务类型标识
     * @param id 业务对象编号
     * @param content 头像地址或含图片链接的正文
     */
    private void link(String type, String id, String content) {
        if (!storage.isConfigured()) {
            return;
        }
        String host = storage.getResourceHost() + "/";
        String uploadHost = storage.getUploadHost() + "/";
        Map<String, SysFileResource> files = new TreeMap<String, SysFileResource>();
        List<String> urls = FileBusinessType.AVATAR.getValue().equals(type) ? List.of(content) : ReUtil.findAllGroup1(IMAGE_URL, content);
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
            if (FileBusinessType.AVATAR.getValue().equals(type) && (!avatar || !owner.equals(id))) {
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
                    .setSourceKey(avatar ? FileSource.AVATAR.getValue() : FileSource.NOTICE.getValue()).setBucketName(storage.getBucket()));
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

    /**
     * 核对存储对象的图片格式和大小，并回填文件大小和上传时间。
     *
     * @param file 待补充元数据的图片资源
     */
    private void loadImageMetadata(SysFileResource file) {
        FilePagePojo.Entry metadata = storage.metadata(file.getObjectKey());
        SysFileReferenceServiceImplFacility.checkImage(file.getSourceKey(), metadata.getContentType(), metadata.getSize());
        file.setFileSize(metadata.getSize())
                .setUploadTime(LocalDateTime.ofInstant(metadata.getModified(), ZoneId.systemDefault()));
    }
}

