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
    @MockitoBean
    private LocalFileStorage storage;
    @Autowired
    private SysUserMapper users;
    @Autowired
    private SysFileResourceMapper files;
    @Autowired
    private SysFileReferenceMapper links;
    @Autowired
    private ISysFileReferenceService references;

    private final String bucket = "it-" + UUID.randomUUID();
    private final SysUser owner = new SysUser().setUserName("file-owner").setNickName("隔离测试用户");
    private final FileAccessPojo access = new FileAccessPojo().setBucketName(bucket).setScope(new DataScopePojo());
    private SysFileResource avatar;
    private SysFileResource document;

    @BeforeEach
    void register() {
        users.insert(owner);
        access.setUserId(owner.getId());
        avatar = file("a.png", "png", AVATAR);
        document = file("b.pdf", "pdf", RESOURCE);
        references.register(List.of(avatar, document));
        assertThat(avatar.getId()).isNotBlank();
        assertThat(document.getId()).isNotBlank();
    }

    @Test
    void replacingAnAvatarChecksMetadataAndReusesTheSameObject() {
        String host = "https://files.example.invalid";
        String key = Constants.FILE_AVATAR_PREFIX + owner.getId() + "/" + "a".repeat(32) + ".png";
        when(storage.isConfigured()).thenReturn(true);
        when(storage.getBucket()).thenReturn(bucket);
        when(storage.getResourceHost()).thenReturn(host);
        when(storage.getUploadHost()).thenReturn(host);
        when(storage.metadata(key)).thenReturn(new FilePagePojo.Entry(key, 32L, Instant.now(), MimeTypeUtils.IMAGE_PNG));

        references.replace(AVATAR, owner.getId(), host + "/" + key);
        references.replace(AVATAR, owner.getId(), host + "/" + key);
        verify(storage, times(2)).metadata(key);
        assertThat(files.lockObjects(bucket, List.of(key))).singleElement().satisfies((SysFileResource row) -> {
            assertThat(row.getFileName()).isEqualTo(AVATAR_NAME);
            assertThat(row.getSysUserId()).isEqualTo(owner.getId());
            assertThat(row.getFileSize()).isEqualTo(32L);
            assertThat(row.getUploadTime()).isNotNull();
            assertThat(links.selectReferences(row.getId(), access)).hasSize(1);
        });
    }

    @Test
    void uploadTaskKeepsItsExactFileAfterRenameAndRespectsTrash() {
        FileQueryDto query = new FileQueryDto().setUploadId("1".repeat(UPLOAD_ID_LENGTH))
                .setUploadName(document.getFileName()).setUploadSize(document.getFileSize());
        String key = SysFileResourceServiceImplFacility.taskObjectKey(query, owner.getId());
        SysFileResource sameName = file(document.getFileName(), document.getExtension(), RESOURCE).setObjectKey(key);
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
        query.setScope(TRASH);
        assertThat(files.selectFiles(query, access, query.toPage())).singleElement()
                .satisfies((FileItemVo item) -> assertThat(item.getFileId()).isEqualTo(copy.getId()));
        query.setUploadSize(null);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.taskObjectKey(query, owner.getId()))
                .isInstanceOf(ServiceException.class).hasMessageContaining("上传任务信息不完整");
    }

    @Test
    void registrationPaginationAndTrashRespectOwnershipAndVersion() {
        references.register(List.of(file("a.png", "png", AVATAR)));
        assertThat(files.lockObjects(bucket, List.of(avatar.getObjectKey()))).singleElement().satisfies((SysFileResource row) -> {
            assertThat(row.getId()).isEqualTo(avatar.getId());
            assertThat(row.getSysUserId()).isEqualTo(owner.getId());
            assertThat(row.getDelFlag()).isEqualTo(Constants.NOT_DELETED);
            assertThat(row.getCreateBy()).isNotBlank();
            assertThat(row.getCreateTime()).isNotNull();
            assertThat(row.getVersion()).isZero();
        });
        FileQueryDto query = new FileQueryDto().setScope(MINE).setSort("fileName").setOrder("asc");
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
        query.setScope(TRASH).setPageNum(1);
        assertThat(files.selectFiles(query, access, query.toPage())).singleElement().satisfies((FileItemVo row) -> {
            assertThat(row.getFileName()).isEqualTo(document.getFileName());
            assertThat(row.getTrashTime()).isNotNull();
            assertThat(row.getVersion()).isOne();
        });
    }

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
        FileQueryDto query = new FileQueryDto().setScope(REFERENCED);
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
            assertThat(row.getBusinessType()).isEqualTo(AVATAR);
            assertThat(row.getBusinessId()).isEqualTo(owner.getId());
            assertThat(row.getBusinessName()).isEqualTo(owner.getUserName());
        });

        references.release(AVATAR, List.of(owner.getId()));
        references.release(AVATAR, List.of(owner.getId()));
        assertThat(links.selectById(reference.getId())).isNull();
        assertThat(files.selectReadableFiles(ids, visitor)).isEmpty();
        query.setScope(UNUSED);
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

    private SysFileResource file(String name, String extension, String source) {
        return new SysFileResource().setBucketName(bucket).setObjectKey(owner.getId() + "/" + name)
                .setSysUserId(owner.getId()).setFileName(name).setExtension(extension)
                .setSourceKey(source).setFileSize(100L).setUploadTime(LocalDateTime.now());
    }

    private SysFileReference avatarReference() {
        return new SysFileReference().setSysFileResourceId(avatar.getId())
                .setBusinessType(AVATAR).setBusinessId(owner.getId());
    }
}
