package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysHolidayEventConverter {
    public HolidayCalendarVo.Event sysHolidayEventToHolidayCalendarVo(SysHolidayEvent event) {
        return new HolidayCalendarVo.Event().setType(event.getEventType()).setName(event.getEventName());
    }
}
