package com.ruoyi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.FileBusinessType;
import com.ruoyi.common.enums.FileScope;
import com.ruoyi.common.enums.FileSource;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.web.service.LocalFileStorage;
import com.ruoyi.system.mapper.SysFileReferenceMapper;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.impl.facility.SysFileResourceServiceImplFacility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.ruoyi.common.constant.FileConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 仅登记隔离测试的文件元数据，不读写对象存储。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_FILE_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = {"xxl.job.enabled=false", "storage.type=local"})
@Transactional
class FileMapperIntegrationTest {
    /** 隔离真实存储访问的模拟客户端。 */
    @MockitoBean
    private LocalFileStorage storage;
    /** 创建文件归属用户的数据映射器。 */
    @Autowired
    private SysUserMapper users;
    /** 文件元数据映射器。 */
    @Autowired
    private SysFileResourceMapper files;
    /** 文件业务引用映射器。 */
    @Autowired
    private SysFileReferenceMapper links;
    /** 文件引用及可见性服务。 */
    @Autowired
    private ISysFileReferenceService references;

    /** 当前测试独立使用的存储空间名。 */
    private final String bucket = "it-" + UUID.randomUUID();
    /** 测试文件的归属用户。 */
    private final SysUser owner = new SysUser().setUserName("file-owner").setNickName("隔离测试用户");
    /** 限定存储空间和访问范围的查询上下文。 */
    private final FileAccessPojo access = new FileAccessPojo().setBucketName(bucket).setScope(new DataScopePojo());
    /** 测试用户的头像文件记录。 */
    private SysFileResource avatar;
    /** 验证重命名和回收行为的普通文件记录。 */
    private SysFileResource document;

    /** 准备文件归属用户、测试存储空间以及已登记的文件。 */
    @BeforeEach
    void register() {
        users.insert(owner);
        access.setUserId(owner.getId());
        avatar = file("a.png", "png", FileSource.AVATAR.getValue());
        document = file("b.pdf", "pdf", FileSource.RESOURCE.getValue());
        references.register(List.of(avatar, document));
        assertThat(avatar.getId()).isNotBlank();
        assertThat(document.getId()).isNotBlank();
    }

    /** 验证更换头像时检查文件元数据并复用同一存储对象。 */
    @Test
    void replacingAnAvatarChecksMetadataAndReusesTheSameObject() {
        String host = "https://files.example.invalid";
        String key = Constants.FILE_AVATAR_PREFIX + owner.getId() + "/" + "a".repeat(32) + ".png";
        when(storage.isConfigured()).thenReturn(true);
        when(storage.getBucket()).thenReturn(bucket);
        when(storage.getResourceHost()).thenReturn(host);
        when(storage.getUploadHost()).thenReturn(host);
        when(storage.metadata(key)).thenReturn(new FilePagePojo.Entry(key, 32L, Instant.now(), MimeTypeUtils.IMAGE_PNG));

        references.replace(FileBusinessType.AVATAR.getValue(), owner.getId(), host + "/" + key);
        references.replace(FileBusinessType.AVATAR.getValue(), owner.getId(), host + "/" + key);
        verify(storage, times(2)).metadata(key);
        assertThat(files.lockObjects(bucket, List.of(key))).singleElement().satisfies((SysFileResource row) -> {
            assertThat(row.getFileName()).isEqualTo(AVATAR_NAME);
            assertThat(row.getSysUserId()).isEqualTo(owner.getId());
            assertThat(row.getFileSize()).isEqualTo(32L);
            assertThat(row.getUploadTime()).isNotNull();
            assertThat(links.selectReferences(row.getId(), access)).hasSize(1);
        });
    }

    /** 验证文件改名后上传任务仍指向原文件，且遵守回收站状态。 */
    @Test
    void uploadTaskKeepsItsExactFileAfterRenameAndRespectsTrash() {
        FileQueryDto query = new FileQueryDto().setUploadId("1".repeat(UPLOAD_ID_LENGTH))
                .setUploadName(document.getFileName()).setUploadSize(document.getFileSize());
        String key = SysFileResourceServiceImplFacility.taskObjectKey(query, owner.getId());
        SysFileResource sameName = file(document.getFileName(), document.getExtension(), FileSource.RESOURCE.getValue()).setObjectKey(key);
        references.register(List.of(sameName));
        SysFileResource copy = files.selectById(sameName.getId());
        copy.setFileName("改名后.pdf");
        assertThat(files.updateById(copy)).isOne();
        access.setUploadObjectKey(key);
        assertThat(files.selectFiles(query, access, query.toPage())).singleElement().satisfies((FileItemVo item) -> {
            assertThat(item.getFileId()).isEqualTo(copy.getId());
            assertThat(item.getFileName()).isEqualTo(copy.getFileName());
        });
        access.setUploadObjectKey(SysFileResourceServiceImplFacility.taskObjectKey(query, owner.getId() + "1"));
        assertThat(files.selectFiles(query, access, query.toPage())).isEmpty();
        access.setUploadObjectKey(key);
        copy.setTrashTime(LocalDateTime.now());
        assertThat(files.updateById(copy)).isOne();
        assertThat(files.selectFiles(query, access, query.toPage())).isEmpty();
        query.setScope(FileScope.TRASH.getValue());
        assertThat(files.selectFiles(query, access, query.toPage())).singleElement()
                .satisfies((FileItemVo item) -> assertThat(item.getFileId()).isEqualTo(copy.getId()));
        query.setUploadSize(null);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.taskObjectKey(query, owner.getId()))
                .isInstanceOf(ServiceException.class).hasMessageContaining("上传任务信息不完整");
    }

    /** 验证登记、分页和回收操作遵守文件归属及版本约束。 */
    @Test
    void registrationPaginationAndTrashRespectOwnershipAndVersion() {
        references.register(List.of(file("a.png", "png", FileSource.AVATAR.getValue())));
        assertThat(files.lockObjects(bucket, List.of(avatar.getObjectKey()))).singleElement().satisfies((SysFileResource row) -> {
            assertThat(row.getId()).isEqualTo(avatar.getId());
            assertThat(row.getSysUserId()).isEqualTo(owner.getId());
            assertThat(row.getDelFlag()).isEqualTo(DeleteFlag.ACTIVE.getValue());
            assertThat(row.getCreateBy()).isNotBlank();
            assertThat(row.getCreateTime()).isNotNull();
            assertThat(row.getVersion()).isZero();
        });
        FileQueryDto query = new FileQueryDto().setScope(FileScope.MINE.getValue()).setSort("fileName").setOrder("asc");
        query.setPageNum(2).setPageSize(1);
        Page<FileItemVo> page = query.toPage();
        assertThat(files.selectFiles(query, access, page)).singleElement().satisfies((FileItemVo row) -> {
            assertThat(row.getFileId()).isEqualTo(document.getId());
            assertThat(row.getOwnerId()).isEqualTo(owner.getId());
            assertThat(row.getOwnerName()).isEqualTo(owner.getUserName());
            assertThat(row.isManageable()).isTrue();
        });
        assertThat(page.getTotal()).isEqualTo(2);
        assertThat(page.getPages()).isEqualTo(2);

        List<String> ids = List.of(document.getId());
        SysFileResource before = files.lockOwnedFiles(ids, access).get(0);
        SysFileResource trash = new SysFileResource().setId(before.getId()).setTrashTime(LocalDateTime.now());
        trash.setVersion(before.getVersion());
        assertThat(files.updateById(trash)).isOne();
        before.setFileName("stale.pdf");
        assertThat(files.updateById(before)).isZero();
        assertThat(files.selectReadableFiles(ids, access)).isEmpty();
        query.setScope(FileScope.TRASH.getValue()).setPageNum(1);
        assertThat(files.selectFiles(query, access, query.toPage())).singleElement().satisfies((FileItemVo row) -> {
            assertThat(row.getFileName()).isEqualTo(document.getFileName());
            assertThat(row.getTrashTime()).isNotNull();
            assertThat(row.getVersion()).isOne();
        });
    }

    /** 验证头像可见范围受限，重新启用后原引用仍有效。 */
    @Test
    void avatarVisibilityRequiresScopeAndReactivationPreservesTheReference() {
        SysFileReference reference = avatarReference();
        links.linkObjects(List.of(reference));
        SysFileReference initial = links.selectById(reference.getId());
        assertThat(initial.getVersion()).isZero();
        assertThat(initial.getSysFileResourceId()).isEqualTo(avatar.getId());
        List<String> ids = List.of(avatar.getId());
        FileAccessPojo visitor = new FileAccessPojo().setBucketName(bucket).setUserId(owner.getId() + "1")
                .setReadUser(true).setScope(new DataScopePojo());
        FileQueryDto query = new FileQueryDto().setScope(FileScope.REFERENCED.getValue());
        assertThat(files.selectReadableFiles(ids, visitor)).isEmpty();
        assertThat(files.selectFiles(query, visitor, query.toPage())).isEmpty();
        assertThat(links.selectReferences(avatar.getId(), visitor)).isEmpty();
        visitor.getScope().setUserId(owner.getId());
        assertThat(files.lockOwnedFiles(ids, visitor)).isEmpty();
        assertThat(files.selectReadableFiles(ids, visitor)).hasSize(1);
        assertThat(files.selectFiles(query, visitor, query.toPage())).singleElement().satisfies((FileItemVo row) -> {
            assertThat(row.getReferenceCount()).isOne();
            assertThat(row.isManageable()).isFalse();
        });
        assertThat(links.selectReferences(avatar.getId(), visitor)).singleElement().satisfies((FileReferenceVo row) -> {
            assertThat(row.getBusinessType()).isEqualTo(FileBusinessType.AVATAR.getValue());
            assertThat(row.getBusinessId()).isEqualTo(owner.getId());
            assertThat(row.getBusinessName()).isEqualTo(owner.getUserName());
        });

        references.release(FileBusinessType.AVATAR.getValue(), List.of(owner.getId()));
        references.release(FileBusinessType.AVATAR.getValue(), List.of(owner.getId()));
        assertThat(links.selectById(reference.getId())).isNull();
        assertThat(files.selectReadableFiles(ids, visitor)).isEmpty();
        query.setScope(FileScope.UNUSED.getValue());
        assertThat(files.selectFiles(query, access, query.toPage())).hasSize(2);
        links.linkObjects(List.of(avatarReference()));
        links.linkObjects(List.of(avatarReference()));
        SysFileReference restored = links.selectById(reference.getId());
        assertThat(restored.getVersion()).isEqualTo(2);
        assertThat(restored.getCreateTime()).isEqualTo(initial.getCreateTime());
        assertThat(restored.getUpdateTime()).isAfterOrEqualTo(initial.getCreateTime());
        assertThat(restored.getUpdateBy()).isNotBlank();
        assertThat(files.selectReadableFiles(ids, visitor)).hasSize(1);
    }

    /**
     * 构造归属于测试用户的文件登记记录。
     *
     * @param name 文件名
     * @param extension 文件扩展名
     * @param source 上传来源标识
     * @return 尚未持久化的文件记录
     */
    private SysFileResource file(String name, String extension, String source) {
        return new SysFileResource().setBucketName(bucket).setObjectKey(owner.getId() + "/" + name)
                .setSysUserId(owner.getId()).setFileName(name).setExtension(extension)
                .setSourceKey(source).setFileSize(100L).setUploadTime(LocalDateTime.now());
    }

    /**
     * 为测试用户构造头像业务引用。
     *
     * @return 指向测试头像文件的引用记录
     */
    private SysFileReference avatarReference() {
        return new SysFileReference().setSysFileResourceId(avatar.getId())
                .setBusinessType(FileBusinessType.AVATAR.getValue()).setBusinessId(owner.getId());
    }
}
