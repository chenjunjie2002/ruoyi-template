package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;

import java.util.List;

public interface ISysHolidayService extends IService<SysHoliday> {
    HolidayCalendarVo getYear(int year);

    HolidayCalendarVo refreshYear(int year);

    int batchInsertOrUpdate(List<SysHoliday> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysHoliday> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysHoliday> list);

    int insertOnDuplicateUpdate(SysHoliday record);

    int insertOnDuplicateUpdateSelective(SysHoliday record);
}
