package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysHolidayEventMapper extends BaseMapper<SysHolidayEvent> {
    List<SysHolidayEvent> lockEvents(@Param("holidayIds") List<String> holidayIds,
                                     @Param("customType") int customType);

    int changeVisibility(@Param("rows") List<SysHolidayEvent> rows, @Param("et") SysHolidayEvent event,
                         @Param("previous") String previous);

    int batchInsertOrUpdate(@Param("list") List<SysHolidayEvent> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysHolidayEvent> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysHolidayEvent> list);

    int insertOnDuplicateUpdate(SysHolidayEvent record);

    int insertOnDuplicateUpdateSelective(SysHolidayEvent record);
}
