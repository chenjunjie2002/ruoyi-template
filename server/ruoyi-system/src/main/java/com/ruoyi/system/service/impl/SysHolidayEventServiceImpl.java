package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.enums.DeleteFlag;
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

/** 管理日历事件，同步历法和公告产生的明细。 */
@Service
public class SysHolidayEventServiceImpl extends ServiceImpl<SysHolidayEventMapper, SysHolidayEvent> implements ISysHolidayEventService {
    /**
     * 按日期记录、类型和名称识别同一事件，供同步时去重和恢复。
     *
     * @param holidayId 日期记录编号
     * @param type 事件类型编码
     * @param name 事件名称
     */
    private record EventKey(String holidayId, Integer type, String name) {
        /**
         * 从事件记录提取日期编号、事件类型和名称，作为同步时的匹配键。
         *
         * @param event 待匹配的日历事件
         */
        EventKey(SysHolidayEvent event) {
            this(event.getSysHolidayId(), event.getEventType(), event.getEventName());
        }
    }

    /**
     * 按日期记录批量读取有效的日历事件。
     *
     * @param days 需要展示事件的日期记录
     * @return 按事件类型和名称排序的事件列表
     */
    @Override
    public List<SysHolidayEvent> listEvents(List<SysHoliday> days) {
        if (days.isEmpty()) {
            return List.of();
        }
        return lambdaQuery().select(SysHolidayEvent::getSysHolidayId, SysHolidayEvent::getEventType, SysHolidayEvent::getEventName)
                .in(SysHolidayEvent::getSysHolidayId, days.stream().map(SysHoliday::getId).toList())
                .orderByAsc(SysHolidayEvent::getEventType, SysHolidayEvent::getEventName).list();
    }

    /**
     * 比对并新增、撤销或恢复历法及公告事件，保留自定义事件。
     *
     * @param days 本次同步涉及的日期记录
     * @param announcement 年度公告，传 null 时仅更新本地历法事件
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void syncEvents(List<SysHoliday> days, HolidaySchedulePojo announcement) {
        if (days.isEmpty()) {
            return;
        }
        List<SysHolidayEvent> existing = baseMapper.lockEvents(days.stream().map(SysHoliday::getId).toList(), CUSTOM.getValue());
        LinkedHashMap<EventKey, SysHolidayEvent> required = new LinkedHashMap<EventKey, SysHolidayEvent>();
        List<SysHoliday> active = days.stream().filter((SysHoliday day) -> DeleteFlag.ACTIVE.getValue().equals(day.getDelFlag())).toList();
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
            if (needed && DeleteFlag.DELETED.getValue().equals(old.getDelFlag())) {
                restore.add(old);
            } else if (!needed && DeleteFlag.ACTIVE.getValue().equals(old.getDelFlag())) {
                retire.add(old);
            }
        }
        changeVisibility(retire, DeleteFlag.ACTIVE.getValue(), DeleteFlag.DELETED.getValue());
        changeVisibility(restore, DeleteFlag.DELETED.getValue(), DeleteFlag.ACTIVE.getValue());
        if (!required.isEmpty() && baseMapper.batchInsertOrUpdate(List.copyOf(required.values())) != required.size()) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
    }

    /**
     * 校验原删除状态和版本后批量撤销或恢复事件。
     *
     * @param rows 待变更事件列表
     * @param previous 预期的原删除标记
     * @param next 目标删除标记
     */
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

    /**
     * 批量插入日历事件，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysHolidayEvent> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除日历事件，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的日历事件主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新日历事件，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysHolidayEvent> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增日历事件，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历事件列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysHolidayEvent> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入日历事件，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的日历事件
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysHolidayEvent record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入日历事件，遇到重复键时更新相应字段。
     *
     * @param record 待写入的日历事件，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysHolidayEvent record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
