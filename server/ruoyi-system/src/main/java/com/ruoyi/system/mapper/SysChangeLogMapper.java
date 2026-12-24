package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysViewerPermissionPojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface SysChangeLogMapper extends BaseMapper<SysChangeLog> {
    int batchInsertOrUpdate(@Param("list") List<SysChangeLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysChangeLog> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysChangeLog> list);

    int insertOnDuplicateUpdate(SysChangeLog record);

    int insertOnDuplicateUpdateSelective(SysChangeLog record);

    int insertOrUpdateWithBLOBs(SysChangeLog record);

    List<String> selectAffectedDeptIds(@Param(SysDept.Fields.deptId) String deptId, @Param(SysDept.Fields.parentId) String parentId);

    List<String> selectDictCodes(@Param(SysDictType.Fields.dictType) String dictType);

    List<Map<String, Object>> selectAuditObjects(@Param(SysChangeLog.Fields.objectType) String objectType,
                                                 @Param("ids") Collection<String> ids);

    List<Map<String, Object>> selectAuditLinks(@Param("relation") String relation,
                                              @Param("ids") Collection<String> ids);

    List<SysChangeLogVo> selectChanges(@Param("query") SysChangeLogQueryDto query,
                                       @Param("objectTypes") Collection<String> objectTypes,
                                       @Param("menuRoles") Collection<String> menuRoles,
                                       @Param("deptScope") String deptScope,
                                       @Param("userScope") String userScope,
                                       @Param("roleScope") String roleScope,
                                       @Param("deletedDetail") boolean deletedDetail);

    List<SysRole> selectViewerRoles(@Param(SysUser.Fields.userId) String userId);

    List<SysViewerPermissionPojo> selectViewerPermissions(@Param("ids") Collection<String> ids,
                                                          @Param("active") String active);
}
