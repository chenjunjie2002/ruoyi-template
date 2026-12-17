package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;

import java.util.List;
import java.util.Map;

public interface ISysChangeLogService extends IService<SysChangeLog> {


    int batchInsertOrUpdate(List<SysChangeLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysChangeLog> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysChangeLog> list);

    int insertOnDuplicateUpdate(SysChangeLog record);

    int insertOnDuplicateUpdateSelective(SysChangeLog record);

    int insertOrUpdateWithBLOBs(SysChangeLog record);

    LoginUser currentViewer();

    Map<String, String> visibleObjects(LoginUser viewer);

    List<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                       String userScope, String roleScope, String deptScope);
}
