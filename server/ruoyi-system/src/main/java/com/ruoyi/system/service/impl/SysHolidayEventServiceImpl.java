package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.ErrorCodeEnums.HOLIDAY_SYNC_CONFLICT;
import static com.ruoyi.common.enums.HolidayEventType.*;
import static com.ruoyi.system.service.impl.facility.SysHolidayEventServiceImplFacility.*;
import static com.ruoyi.system.service.impl.facility.SysHolidayServiceImplFacility.*;

@Service
public class SysHolidayEventServiceImpl extends ServiceImpl<SysHolidayEventMapper, SysHolidayEvent> implements ISysHolidayEventService {
    private record EventKey(String holidayId, Integer type, String name) {
        EventKey(SysHolidayEvent event) {
            this(event.getHolidayId(), event.getEventType(), event.getEventName());
        }
    }

    @Override
    public List<SysHolidayEvent> listEvents(List<SysHoliday> days) {
        if (days.isEmpty()) {
            return List.of();
        }
        return lambdaQuery().select(SysHolidayEvent::getHolidayId, SysHolidayEvent::getEventType, SysHolidayEvent::getEventName)
                .in(SysHolidayEvent::getHolidayId, days.stream().map(SysHoliday::getId).toList())
                .orderByAsc(SysHolidayEvent::getEventType, SysHolidayEvent::getEventName).list();
    }

    /** 与日期一起提交。只修改变化的明细，已撤回的事件恢复时继续使用原主键。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void syncEvents(List<SysHoliday> days, HolidaySchedulePojo announcement) {
        if (days.isEmpty()) {
            return;
        }
        var existing = baseMapper.lockEvents(days.stream().map(SysHoliday::getId).toList(), CUSTOM.getValue());
        var required = new LinkedHashMap<EventKey, SysHolidayEvent>();
        var active = days.stream().filter(day -> ACTIVE.equals(day.getDelFlag())).toList();
        for (var day : active) {
            // 跨年公告只保存调休，历法事件由实际日期所属年份维护。
            if (day.getHolidayDate().getYear() == day.getScheduleYear()) {
                for (var event : calendarEvents(day)) {
                    required.put(new EventKey(event), event);
                }
            }
        }
        if (announcement != null) {
            var dates = active.stream().collect(Collectors.toMap(day -> day.getHolidayDate().toString(), SysHoliday::getId));
            for (var entry : announcement.getDays()) {
                int type = (entry.getIsOffDay() ? PUBLIC_HOLIDAY : MAKEUP).getValue();
                for (String name : eventNames(entry.getName())) {
                    var event = event(dates.get(entry.getDate()), type, name);
                    required.put(new EventKey(event), event);
                }
            }
        } else {
            // 首次补齐历法时保留已迁移的公告，将合写的多个节名拆开。
            var ids = active.stream().map(SysHoliday::getId).collect(Collectors.toSet());
            for (var old : existing) {
                if (ACTIVE.equals(old.getDelFlag()) && ids.contains(old.getHolidayId())
                        && HolidayEventType.isAnnouncement(old.getEventType())) {
                    for (String name : eventNames(old.getEventName())) {
                        var event = event(old.getHolidayId(), old.getEventType(), name);
                        required.put(new EventKey(event), event);
                    }
                }
            }
        }
        var retire = new ArrayList<String>();
        var restore = new ArrayList<String>();
        for (var old : existing) {
            boolean needed = required.remove(new EventKey(old)) != null;
            if (needed && RETIRED.equals(old.getDelFlag())) {
                restore.add(old.getId());
            } else if (!needed && ACTIVE.equals(old.getDelFlag())) {
                retire.add(old.getId());
            }
        }
        changeVisibility(retire, ACTIVE, RETIRED);
        changeVisibility(restore, RETIRED, ACTIVE);
        if (!required.isEmpty() && baseMapper.batchInsertOrUpdate(List.copyOf(required.values())) != required.size()) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
    }

    private void changeVisibility(List<String> ids, String previous, String next) {
        if (ids.isEmpty()) {
            return;
        }
        var change = new SysHolidayEvent();
        change.setDelFlag(next);
        if (baseMapper.changeVisibility(ids, change, previous) != ids.size()) {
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
