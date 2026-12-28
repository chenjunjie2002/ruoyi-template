package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.converter.SysHolidayConverter;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.feign.HolidayFeign;
import com.ruoyi.system.mapper.SysHolidayMapper;
import com.ruoyi.system.service.ISysHolidayEventService;
import com.ruoyi.system.service.ISysHolidayService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.ErrorCodeEnums.*;
import static com.ruoyi.common.enums.HolidayEventType.SOLAR_TERM;
import static com.ruoyi.system.service.impl.facility.SysHolidayServiceImplFacility.*;

/** 按公历年查询日历并同步外部节假日公告。 */
@Service
@Log4j2
@RequiredArgsConstructor
public class SysHolidayServiceImpl extends ServiceImpl<SysHolidayMapper, SysHoliday> implements ISysHolidayService {
    private final HolidayFeign holidayFeign;
    private final ISysHolidayEventService eventService;

    /**
     * 读取公历年日历，按需补齐缺失日期和本地历法事件，查询期间不访问外部公告接口。
     *
     * @param year 待查询的公历年
     * @return 包含节日、节气和调休安排的年度日历
     */
    @Override
    @Cacheable(cacheNames = CACHE, key = "#p0")
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public HolidayCalendarVo getYear(int year) {
        checkYear(year);
        List<SysHoliday> rows = calendarDays(year);
        List<SysHolidayEvent> events = eventService.listEvents(rows);
        int length = Year.of(year).length();
        boolean missingDates = rows.stream().filter((SysHoliday row) -> row.getScheduleYear() == year).count() != length;
        if (missingDates || events.stream().filter((SysHolidayEvent event) -> SOLAR_TERM.getValue().equals(event.getEventType())).count()
                != SOLAR_TERMS_PER_YEAR) {
            // 按需补全日期和历法事件。普通查询始终不调用外部接口。
            if (missingDates) {
                baseMapper.ensureDays(SysHolidayConverter.localDays(year));
            }
            List<SysHoliday> locked = baseMapper.lockSchedule(year);
            if (locked.stream().filter((SysHoliday day) -> DeleteFlag.ACTIVE.getValue().equals(day.getDelFlag())
                    && day.getHolidayDate().getYear() == year).count() != length) {
                throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
            }
            eventService.syncEvents(locked, null);
            rows = calendarDays(year);
            events = eventService.listEvents(rows);
        }
        return SysHolidayConverter.sysHolidayToHolidayCalendarVo(year, rows, events);
    }

    /**
     * 读取本年和次年公告中落在指定公历年内的日期记录。
     *
     * @param year 待查询的公历年
     * @return 按公历日期和公告年份排序的日期记录
     */
    private List<SysHoliday> calendarDays(int year) {
        Year calendar = Year.of(year);
        return lambdaQuery()
                .select(SysHoliday::getId, SysHoliday::getHolidayDate, SysHoliday::getScheduleYear,
                        SysHoliday::getDayType, SysHoliday::getIsWeekend, SysHoliday::getSyncedAt)
                .in(SysHoliday::getScheduleYear, year, year + 1)
                .between(SysHoliday::getHolidayDate, calendar.atDay(1), calendar.atDay(calendar.length()))
                .orderByAsc(SysHoliday::getHolidayDate, SysHoliday::getScheduleYear).list();
    }

    /**
     * 拉取并校验年度公告，锁定日期后同步放假、补班和事件，防止覆盖较新的同步结果。
     *
     * @param year 需要同步的公告年份
     * @return 同步后的年度日历
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CachePut(cacheNames = CACHE, key = "#p0")
    @CacheEvict(cacheNames = CACHE, key = "#p0 - 1")
    public HolidayCalendarVo refreshYear(int year) {
        checkYear(year);
        LocalDateTime startedAt = LocalDateTime.now(TIME_ZONE);
        HolidaySchedulePojo calendar;
        try {
            calendar = holidayFeign.getYear(year);
        } catch (FeignException.NotFound ex) {
            throw new ServiceException(HOLIDAY_UNPUBLISHED);
        } catch (FeignException ex) {
            log.warn("获取 {} 年节假日失败，状态码 {}", year, ex.status(), ex);
            throw new ServiceException(HOLIDAY_UNAVAILABLE);
        }
        checkCalendar(year, calendar);
        // 外部公告通过校验后才锁定本年度，避免较慢的请求覆盖期间已提交的同步。
        List<SysHoliday> previous = baseMapper.lockSchedule(year);
        if (previous.stream().anyMatch((SysHoliday old) -> old.getSyncedAt() != null && old.getSyncedAt().isAfter(startedAt))) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
        LocalDateTime syncedAt = LocalDateTime.now(TIME_ZONE).truncatedTo(ChronoUnit.MILLIS);
        List<SysHoliday> rows = SysHolidayConverter.holidaySchedulePojoToSysHoliday(calendar, previous, syncedAt);
        if (baseMapper.saveSchedule(rows) < rows.size()) {
            throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
        }
        eventService.syncEvents(rows, calendar);
        List<SysHoliday> current = calendarDays(year);
        return SysHolidayConverter.sysHolidayToHolidayCalendarVo(year, current, eventService.listEvents(current));
    }

    /**
     * 批量插入日历日期，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysHoliday> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除日历日期，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的日历日期主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新日历日期，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysHoliday> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增日历日期，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysHoliday> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入日历日期，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的日历日期
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysHoliday record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入日历日期，遇到重复键时更新相应字段。
     *
     * @param record 待写入的日历日期，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysHoliday record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
