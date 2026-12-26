package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysHolidayMapper extends BaseMapper<SysHoliday> {
    List<SysHoliday> lockSchedule(@Param("year") int year);

    int saveSchedule(@Param("list") List<SysHoliday> list);

    int ensureDays(@Param("list") List<SysHoliday> list);

    int batchInsertOrUpdate(@Param("list") List<SysHoliday> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysHoliday> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysHoliday> list);

    int insertOnDuplicateUpdate(SysHoliday record);

    int insertOnDuplicateUpdateSelective(SysHoliday record);
}
