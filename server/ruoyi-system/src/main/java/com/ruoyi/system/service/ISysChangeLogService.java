package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import com.ruoyi.common.core.page.PageRes;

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

    SysChangeOptionsVo changeOptions();

    PageRes<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                          DataScopePojo userScope, DataScopePojo roleScope, DataScopePojo deptScope);
}
