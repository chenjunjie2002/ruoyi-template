package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.enums.HolidayEventType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysHolidayEventMapper;
import com.ruoyi.system.service.ISysHolidayEventService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.ruoyi.common.enums.ErrorCodeEnums.HOLIDAY_SYNC_CONFLICT;
import static com.ruoyi.common.enums.HolidayEventType.*;
import static com.ruoyi.system.service.impl.facility.SysHolidayEventServiceImplFacility.*;
import static com.ruoyi.system.service.impl.facility.SysHolidayServiceImplFacility.*;

@Service
public class SysHolidayEventServiceImpl extends ServiceImpl<SysHolidayEventMapper, SysHolidayEvent> implements ISysHolidayEventService {
    private record EventKey(String holidayId, Integer type, String name) {
        EventKey(SysHolidayEvent event) {
            this(event.getSysHolidayId(), event.getEventType(), event.getEventName());
        }
    }

    @Override
    public List<SysHolidayEvent> listEvents(List<SysHoliday> days) {
        if (days.isEmpty()) {
            return List.of();
        }
        return lambdaQuery().select(SysHolidayEvent::getSysHolidayId, SysHolidayEvent::getEventType, SysHolidayEvent::getEventName)
                .in(SysHolidayEvent::getSysHolidayId, days.stream().map(SysHoliday::getId).toList())
                .orderByAsc(SysHolidayEvent::getEventType, SysHolidayEvent::getEventName).list();
    }

    /** 与日期一起提交。只修改变化的明细，已撤回的事件恢复时继续使用原主键。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void syncEvents(List<SysHoliday> days, HolidaySchedulePojo announcement) {
        if (days.isEmpty()) {
            return;
        }
        List<SysHolidayEvent> existing = baseMapper.lockEvents(days.stream().map(SysHoliday::getId).toList(), CUSTOM.getValue());
        LinkedHashMap<EventKey, SysHolidayEvent> required = new LinkedHashMap<EventKey, SysHolidayEvent>();
        List<SysHoliday> active = days.stream().filter((SysHoliday day) -> Constants.NOT_DELETED.equals(day.getDelFlag())).toList();
        for (SysHoliday day : active) {
            // 跨年公告只保存调休，历法事件由实际日期所属年份维护。
            if (day.getHolidayDate().getYear() == day.getScheduleYear()) {
                for (SysHolidayEvent event : calendarEvents(day)) {
                    required.put(new EventKey(event), event);
                }
            }
        }
        if (announcement != null) {
            Map<String, String> dates = active.stream()
                    .collect(Collectors.toMap((SysHoliday day) -> day.getHolidayDate().toString(), SysHoliday::getId));
            for (HolidaySchedulePojo.Day entry : announcement.getDays()) {
                int type = (entry.getIsOffDay() ? PUBLIC_HOLIDAY : MAKEUP).getValue();
                for (String name : eventNames(entry.getName())) {
                    SysHolidayEvent event = event(dates.get(entry.getDate()), type, name);
                    required.put(new EventKey(event), event);
                }
            }
        }
        ArrayList<SysHolidayEvent> retire = new ArrayList<SysHolidayEvent>();
        ArrayList<SysHolidayEvent> restore = new ArrayList<SysHolidayEvent>();
        for (SysHolidayEvent old : existing) {
            // 本地历法计算不调整公告事件，只有同步公告时才允许撤回或恢复。
            if (announcement == null && HolidayEventType.isAnnouncement(old.getEventType())) {
                continue;
            }
            boolean needed = required.remove(new EventKey(old)) != null;
            if (needed && Constants.DELETED.equals(old.getDelFlag())) {
                restore.add(old);
            } else if (!needed && Constants.NOT_DELETED.equals(old.getDelFlag())) {
                retire.add(old);
            }
        }
        changeVisibility(retire, Constants.NOT_DELETED, Constants.DELETED);
        changeVisibility(restore, Constants.DELETED, Constants.NOT_DELETED);
        if (!required.isEmpty() && baseMapper.batchInsertOrUpdate(List.copyOf(required.values())) != required.size()) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
    }

    private void changeVisibility(List<SysHolidayEvent> rows, String previous, String next) {
        if (rows.isEmpty()) {
            return;
        }
        SysHolidayEvent change = new SysHolidayEvent();
        change.setDelFlag(next);
        if (baseMapper.changeVisibility(rows, change, previous) != rows.size()) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
    }

    @Override
    public int batchInsertOrUpdate(List<SysHolidayEvent> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysHolidayEvent> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysHolidayEvent> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysHolidayEvent record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysHolidayEvent record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
