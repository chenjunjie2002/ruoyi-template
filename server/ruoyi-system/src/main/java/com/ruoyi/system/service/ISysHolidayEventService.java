package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;

import java.util.List;

public interface ISysHolidayEventService extends IService<SysHolidayEvent> {
    List<SysHolidayEvent> listEvents(List<SysHoliday> days);

    void syncEvents(List<SysHoliday> days, HolidaySchedulePojo announcement);

    int batchInsertOrUpdate(List<SysHolidayEvent> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysHolidayEvent> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysHolidayEvent> list);

    int insertOnDuplicateUpdate(SysHolidayEvent record);

    int insertOnDuplicateUpdateSelective(SysHolidayEvent record);

}
