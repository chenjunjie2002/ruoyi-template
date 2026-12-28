package com.ruoyi;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.RegionConstants;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.FileScope;
import com.ruoyi.common.enums.FileSource;
import com.ruoyi.common.enums.RegionLevel;
import com.ruoyi.common.enums.UserSex;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.service.impl.facility.SysFileReferenceServiceImplFacility;
import com.ruoyi.system.service.impl.facility.SysFileResourceServiceImplFacility;
import com.ruoyi.system.service.impl.facility.SysRegionServiceImplFacility;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/** 对地区层级、文件资源及引用规则做纯内存单元测试。 */
class ResourceServiceTest {
    /** 校验字符串编码和整数层级，选填字段可空，必填字段仍需提交。 */
    @Test
    void validatesEnumCodesWithoutConvertingFieldTypes() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            for (FileScope scope : FileScope.values()) {
                assertThat(validator.validateValue(FileQueryDto.class, FileQueryDto.Fields.scope, scope.getValue())).isEmpty();
            }
            for (FileSource source : FileSource.values()) {
                assertThat(validator.validateValue(FileUploadDto.class, FileUploadDto.Fields.sourceKey, source.getValue())).isEmpty();
            }
            assertThat(validator.validateValue(FileQueryDto.class, FileQueryDto.Fields.sourceKey, null)).isEmpty();
            assertThat(validator.validateValue(FileUploadDto.class, FileUploadDto.Fields.sourceKey, null)).isNotEmpty();
            assertThat(validator.validateValue(FileQueryDto.class, FileQueryDto.Fields.scope, FileScope.MINE.getLabel())).isNotEmpty();
            assertThat(validator.validateValue(FileUploadDto.class, FileUploadDto.Fields.sourceKey, FileScope.MINE.getValue())).isNotEmpty();
            for (RegionLevel level : RegionLevel.values()) {
                assertThat(validator.validateValue(RegionEditDto.class, RegionEditDto.Fields.regionLevel, level.getValue())).isEmpty();
            }
            assertThat(validator.validateValue(RegionCreateDto.class, RegionCreateDto.Fields.regionLevel, null)).isNotEmpty();
            assertThat(validator.validateValue(RegionCreateDto.class, RegionCreateDto.Fields.regionLevel,
                    RegionLevel.COUNTY.getValue() + 1)).isNotEmpty();
            assertThat(validator.validateValue(RegionStatusDto.class, RegionStatusDto.Fields.status, EnableStatus.DISABLED.getValue())).isEmpty();
            assertThat(validator.validateValue(RegionStatusDto.class, RegionStatusDto.Fields.status, UserSex.UNKNOWN.getValue())).isNotEmpty();
            assertThat(validator.validateValue(UpdateUserProfileDto.class, UpdateUserProfileDto.Fields.sex, UserSex.UNKNOWN.getValue())).isEmpty();
        }
    }

    /** 允许省直管区县，停用的上级可回显旧记录，但不可新建下级。 */
    @Test
    void validatesRegionParentsAndStatus() {
        SysRegion parent = new SysRegion().setId("110000").setRegionLevel(RegionLevel.PROVINCE.getValue())
                .setSysRegionId(RegionConstants.ROOT).setStatus(EnableStatus.NORMAL.getValue());
        SysRegion child = new SysRegion().setId("110101").setRegionLevel(RegionLevel.COUNTY.getValue()).setSysRegionId(parent.getId());
        assertThat(SysRegionServiceImplFacility.validateHierarchy(child, List.of(parent), true)).isFalse();
        parent.setStatus(EnableStatus.DISABLED.getValue());
        assertThatThrownBy(() -> SysRegionServiceImplFacility.validateHierarchy(child, List.of(parent), true))
                .hasMessageContaining("已停用");
        assertThat(SysRegionServiceImplFacility.validateHierarchy(child, List.of(parent, child), false)).isFalse();
        assertThatThrownBy(() -> SysRegionServiceImplFacility.checkChildLevel(true)).isInstanceOf(ServiceException.class);
    }

    /** 区划代码为六位字符，中心经纬度同时填写或清空。 */
    @Test
    void validatesRegionCodeAndCenter() {
        SysRegionServiceImplFacility.checkCode("110000");
        assertThatThrownBy(() -> SysRegionServiceImplFacility.checkCode("11000")).isInstanceOf(ServiceException.class);
        SysRegion region = new SysRegion().setCenterLongitude(BigDecimal.ZERO);
        assertThatThrownBy(() -> SysRegionServiceImplFacility.checkCenter(region)).hasMessageContaining("同时");
        SysRegionServiceImplFacility.checkCenter(region.setCenterLatitude(BigDecimal.ZERO));
    }

    /** 上传重试命中原任务，用户隔离，不完整的任务信息不可用作查询条件。 */
    @Test
    void scopesUploadTasksByOwner() {
        FileQueryDto task = new FileQueryDto().setUploadId("a".repeat(FileConstants.UPLOAD_ID_LENGTH));
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.taskObjectKey(task, "23")).hasMessageContaining("不完整");
        task.setUploadName("报价.pdf").setUploadSize(32L);
        String key = SysFileResourceServiceImplFacility.taskObjectKey(task, "23");
        assertThat(key).matches(FileConstants.RESOURCE_OBJECT)
                .isEqualTo(SysFileResourceServiceImplFacility.taskObjectKey(task, "23"))
                .isNotEqualTo(SysFileResourceServiceImplFacility.taskObjectKey(task, "24"));
        SysFileResource file = new SysFileResource().setSourceKey(FileSource.RESOURCE.getValue()).setObjectKey(key).setBucketName("test");
        SysFileResourceServiceImplFacility.verifyObject(file, true, "test");
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.verifyObject(file, true, "other"))
                .isInstanceOf(ServiceException.class);
    }

    /** 不允许越权批量下载、伪装文件名或不支持的预览格式。 */
    @Test
    void checksFileAccessAndPreview() {
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkAccess(2, 1, false)).hasMessageContaining("无权访问");
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkResourceUpload(true, false)).isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkUpload(FileSource.AVATAR.getValue(), "x.jpg", "jpg"))
                .isInstanceOf(ServiceException.class);
        assertThat(SysFileResourceServiceImplFacility.previewType("jpg")).isEqualTo("image/jpeg");
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.previewType("zip")).isInstanceOf(ServiceException.class);
    }

    /** 重命名保留扩展名，回收与还原检查当前状态，引用未解除时不可删除。 */
    @Test
    void validatesRenameTrashRestoreAndPurge() {
        SysFileResource file = new SysFileResource().setExtension("png").setUploadTime(LocalDateTime.now());
        file.setVersion(3);
        SysFileResourceServiceImplFacility.checkRename(file, "图.PNG", 3);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkRename(file, "图.png", 2)).hasMessageContaining("变更");
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkRename(file, "图.jpg", 3)).hasMessageContaining("扩展名");
        SysFileResourceServiceImplFacility.checkTrash(List.of(file), false);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkPurge(file)).hasMessageContaining("回收站");
        file.setTrashTime(LocalDateTime.now());
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.checkTrash(List.of(file), false)).hasMessageContaining("变更");
        SysFileResourceServiceImplFacility.checkTrash(List.of(file), true);
        SysFileResourceServiceImplFacility.checkPurge(file);
        assertThatThrownBy(() -> SysFileResourceServiceImplFacility.requireUnused(true)).hasMessageContaining("引用");
        assertThatThrownBy(() -> SysFileReferenceServiceImplFacility.checkStored(1, List.of(file))).hasMessageContaining("回收站");
    }

    /** 公告和头像引用图片的类型和大小均受限。 */
    @Test
    void validatesBusinessReferences() {
        SysFileReferenceServiceImplFacility.checkImage(FileSource.NOTICE.getValue(), "image/jpeg", Constants.FILE_MAX_BYTES);
        assertThatThrownBy(() -> SysFileReferenceServiceImplFacility.checkImage(FileSource.AVATAR.getValue(), "image/jpeg", 1L))
                .hasMessageContaining("格式");
        assertThatThrownBy(() -> SysFileReferenceServiceImplFacility.checkImage(FileSource.NOTICE.getValue(), "image/png", 0L))
                .hasMessageContaining("大小");
        assertThatThrownBy(() -> SysFileReferenceServiceImplFacility.requireReadable(List.of())).hasMessageContaining("无权查看");
    }
}
