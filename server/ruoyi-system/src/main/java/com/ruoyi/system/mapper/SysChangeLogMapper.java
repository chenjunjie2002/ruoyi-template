package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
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

    List<String> selectAffectedDeptIds(@Param("deptId") String deptId, @Param("parentId") String parentId);

    List<String> selectDictCodes(String dictType);

    List<Map<String, Object>> selectAuditObjects(@Param("objectType") String objectType,
                                                 @Param("ids") Collection<String> ids);

    List<Map<String, Object>> selectAuditLinks(@Param("relation") String relation,
                                               @Param("ids") Collection<String> ids);

    List<SysChangeLogVo> selectChanges(@Param("query") SysChangeLogQueryDto query,
                                       @Param("objectTypes") Collection<String> objectTypes,
                                       @Param("menuRoles") Collection<String> menuRoles,
                                       @Param("deptScope") DataScopePojo deptScope,
                                       @Param("userScope") DataScopePojo userScope,
                                       @Param("roleScope") DataScopePojo roleScope,
                                       @Param("deletedDetail") boolean deletedDetail,
                                       @Param("page") IPage<SysChangeLogVo> page);

    List<SysRole> selectViewerRoles(@Param("userId") String userId);
}
