package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.system.domain.SysChangeLog;
import com.ruoyi.system.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.system.domain.vo.SysChangeLogVo;

import java.util.List;

public interface ISysChangeLogService extends IService<SysChangeLog> {


    int batchInsertOrUpdate(List<SysChangeLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysChangeLog> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysChangeLog> list);

    int insertOnDuplicateUpdate(SysChangeLog record);

    int insertOnDuplicateUpdateSelective(SysChangeLog record);

    int insertOrUpdateWithBLOBs(SysChangeLog record);

    LoginUser currentViewer();

    List<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, String userScope,
                                       String roleScope, boolean deletedDetail);
}
