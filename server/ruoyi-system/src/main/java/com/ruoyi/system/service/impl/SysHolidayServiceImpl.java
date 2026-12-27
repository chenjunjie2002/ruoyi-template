package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.converter.SysHolidayConverter;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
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

@Service
@Log4j2
@RequiredArgsConstructor
public class SysHolidayServiceImpl extends ServiceImpl<SysHolidayMapper, SysHoliday> implements ISysHolidayService {
    private final HolidayFeign holidayFeign;
    private final ISysHolidayEventService eventService;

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
            if (locked.stream().filter((SysHoliday day) -> Constants.NOT_DELETED.equals(day.getDelFlag())
                    && day.getHolidayDate().getYear() == year).count() != length) {
                throw new ServiceException(HOLIDAY_SYNC_CONFLICT);
            }
            eventService.syncEvents(locked, null);
            rows = calendarDays(year);
            events = eventService.listEvents(rows);
        }
        return SysHolidayConverter.sysHolidayToHolidayCalendarVo(year, rows, events);
    }

    private List<SysHoliday> calendarDays(int year) {
        Year calendar = Year.of(year);
        return lambdaQuery()
                .select(SysHoliday::getId, SysHoliday::getHolidayDate, SysHoliday::getScheduleYear,
                        SysHoliday::getDayType, SysHoliday::getIsWeekend, SysHoliday::getSyncedAt)
                .in(SysHoliday::getScheduleYear, year, year + 1)
                .between(SysHoliday::getHolidayDate, calendar.atDay(1), calendar.atDay(calendar.length()))
                .orderByAsc(SysHoliday::getHolidayDate, SysHoliday::getScheduleYear).list();
    }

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

    @Override
    public int batchInsertOrUpdate(List<SysHoliday> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysHoliday> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysHoliday> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysHoliday record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysHoliday record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
