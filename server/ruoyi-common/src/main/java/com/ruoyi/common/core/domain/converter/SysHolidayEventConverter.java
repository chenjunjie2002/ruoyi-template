package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import lombok.experimental.UtilityClass;

/** 将日历事件转换为当天展示的类型和名称。 */
@UtilityClass
public class SysHolidayEventConverter {
    /**
     * 提取日历事件在日期选择器中展示的类型和名称。
     *
     * @param event 日期关联的事件
     * @return 当日的一条事件明细
     */
    public HolidayCalendarVo.Event sysHolidayEventToHolidayCalendarVo(SysHolidayEvent event) {
        return new HolidayCalendarVo.Event().setType(event.getEventType()).setName(event.getEventName());
    }
}
