package com.ruoyi;

import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysHolidayEventMapper;
import com.ruoyi.system.mapper.SysHolidayMapper;
import com.ruoyi.system.service.ISysHolidayEventService;
import com.ruoyi.system.service.ISysHolidayService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.ErrorCodeEnums.*;
import static com.ruoyi.common.enums.HolidayDayType.HOLIDAY;
import static com.ruoyi.common.enums.HolidayDayType.MAKEUP_WORKDAY;
import static com.ruoyi.common.enums.HolidayDayType.WEEKEND;
import static com.ruoyi.common.enums.HolidayEventType.*;
import static org.assertj.core.api.Assertions.*;

/** 仅在专用的空白年度和隔离的 MySQL、Redis 中验证真实的 Feign、事务和缓存。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_HOLIDAY_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = "xxl.job.enabled=false")
class HolidayPersistenceIntegrationTest {
    /** 用于隔离排班数据的测试年度。 */
    private static final int YEAR = 2012;
    /** 该年度日历的 Redis 缓存键。 */
    private static final String KEY = CACHE + "::" + YEAR;
    /** 含跨年日期的初始放假安排。 */
    private static final String ORIGINAL = """
            {"year":2012,"days":[{"date":"2011-12-31","name":"元旦","isOffDay":true},
             {"date":"2012-02-04","name":"春节","isOffDay":false},{"date":"2012-02-10","name":"春节","isOffDay":true},
             {"date":"2012-10-01","name":"国庆节、中秋节","isOffDay":true},
             {"date":"2012-10-01","name":"国庆节","isOffDay":true}]}
            """;
    /** 用于验证重新同步的修订版放假安排。 */
    private static final String REVISED = """
            {"year":2012,"days":[{"date":"2012-02-10","name":"春节","isOffDay":true}]}
            """;
    /** 本地节假日数据源累计收到的请求数。 */
    private static final AtomicInteger CALLS = new AtomicInteger();
    /** 模拟远程排班数据源的本地 HTTP 服务。 */
    private static HttpServer upstream;
    /** 模拟数据源返回的正文，为 null 时模拟服务不可用。 */
    private static volatile String response;

    /** 日历同步及年度查询服务。 */
    @Autowired private ISysHolidayService holidays;
    /** 日历事件维护服务。 */
    @Autowired private ISysHolidayEventService events;
    /** 日历日期记录映射器。 */
    @Autowired private SysHolidayMapper mapper;
    /** 日历事件记录映射器。 */
    @Autowired private SysHolidayEventMapper eventMapper;
    /** 直接核验日历落库结果的 JDBC 模板。 */
    @Autowired private JdbcTemplate db;
    /** 核对与清理年度缓存的 Redis 模板。 */
    @Autowired private StringRedisTemplate redis;
    /** 控制测试写入事务边界的模板。 */
    @Autowired private TransactionTemplate transactions;

    /**
     * 启动本地节假日数据源并将测试下载地址指向该服务。
     *
     * @param properties 用于覆盖配置的动态属性注册器
     * @throws IOException 创建本地 HTTP 服务失败时
     */
    @DynamicPropertySource
    static void source(DynamicPropertyRegistry properties) throws IOException {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/2012.json", (HttpExchange exchange) -> {
            try (exchange) {
                CALLS.incrementAndGet();
                String body = response;
                if (body == null) {
                    exchange.sendResponseHeaders(503, -1);
                    return;
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        upstream.start();
        properties.add("holiday.url", () -> "http://127.0.0.1:" + upstream.getAddress().getPort());
    }

    /** 在测试结束后停止本地节假日数据源。 */
    @AfterAll
    static void stopSource() {
        if (upstream != null) {
            upstream.stop(0);
        }
    }

    /** 验证生成的数据库操作与乐观锁作用于同一条日历记录。 */
    @Test
    @Transactional(rollbackFor = Exception.class)
    void generatedStatementsAndOptimisticLockUseTheSameRow() {
        SysHoliday row = new SysHoliday().setScheduleYear(YEAR).setHolidayDate(LocalDate.of(YEAR, 1, 1))
                .setDayType(HOLIDAY.getValue()).setIsWeekend(false).setSyncedAt(LocalDateTime.now());
        row.setDelFlag(DeleteFlag.ACTIVE.getValue());
        assertThat(mapper.insertOnDuplicateUpdate(row)).isOne();
        row.setDayType(MAKEUP_WORKDAY.getValue());
        assertThat(mapper.batchInsertOrUpdate(List.of(row))).isPositive();
        SysHoliday stale = mapper.selectById(row.getId());
        assertThat(stale.getDayType()).isEqualTo(MAKEUP_WORKDAY.getValue());
        assertThat(mapper.updateById(row.setDayType(HOLIDAY.getValue()))).isOne();
        assertThat(mapper.updateById(stale)).isZero();
        SysHolidayEvent event = new SysHolidayEvent().setSysHolidayId(row.getId())
                .setEventType(PUBLIC_HOLIDAY.getValue()).setEventName("元旦、特别休假");
        assertThat(eventMapper.insert(event)).isOne();
        List<SysHolidayEvent> locked = eventMapper.lockEvents(List.of(row.getId()), CUSTOM.getValue());
        assertThat(locked).hasSize(1);
        SysHolidayEvent retired = new SysHolidayEvent();
        retired.setDelFlag(DeleteFlag.DELETED.getValue());
        assertThat(eventMapper.changeVisibility(locked, retired, DeleteFlag.ACTIVE.getValue())).isOne();
        assertThat(eventMapper.selectById(event.getId())).isNull();
        SysHolidayEvent active = new SysHolidayEvent();
        active.setDelFlag(DeleteFlag.ACTIVE.getValue());
        assertThat(eventMapper.changeVisibility(locked, active, DeleteFlag.DELETED.getValue())).isZero();
        List<SysHolidayEvent> current = eventMapper.lockEvents(List.of(row.getId()), CUSTOM.getValue());
        assertThat(current.getFirst().getVersion()).isOne();
        assertThat(eventMapper.changeVisibility(current, active, DeleteFlag.DELETED.getValue())).isOne();
        events.syncEvents(List.of(mapper.selectById(row.getId())), null);
        SysHolidayEvent announcement = eventMapper.selectById(event.getId());
        assertThat(announcement.getVersion()).isEqualTo(2);
        assertThat(announcement.getEventName()).isEqualTo(event.getEventName());

        assertThat(mapper.deleteById(row.getId())).isOne();
        assertThat(mapper.selectById(row.getId())).isNull();
    }

    /** 验证全年日历入库后可直接从数据库重建缓存，无需再次下载。 */
    @Test
    void storesWholeYearAndRebuildsCacheWithoutDownloading() {
        int prior = YEAR - 1;
        String previousKey = CACHE + "::" + prior;
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year IN (?, ?)",
                Integer.class, prior, YEAR)).isZero();
        assertThat(redis.hasKey(KEY)).isFalse();
        assertThat(redis.hasKey(previousKey)).isFalse();
        try {
            HolidayCalendarVo local = holidays.getYear(YEAR);
            assertThat(local.getSyncedAt()).isNull();
            assertThat(local.getDays()).hasSize(366);
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(WEEKEND.getValue());
            assertThat(local.getDays().stream().flatMap((HolidayCalendarVo.Day d) -> d.getEvents().stream())
                    .filter((HolidayCalendarVo.Event e) -> SOLAR_TERM.getValue().equals(e.getType()))).hasSize(SOLAR_TERMS_PER_YEAR);
            SysHolidayEvent extra = new SysHolidayEvent().setSysHolidayId(db.queryForObject(
                    "SELECT id FROM sys_holiday WHERE schedule_year=? AND holiday_date='2012-02-04'", String.class, YEAR))
                    .setEventType(CUSTOM.getValue()).setEventName("公司纪念日");
            eventMapper.insert(extra);
            assertThat(CALLS).hasValue(0);
            response = ORIGINAL;
            HolidayCalendarVo initial = holidays.refreshYear(YEAR);
            assertThat(initial.getDays()).hasSize(366);
            assertThat(initial.getSyncedAt()).isNotBlank();
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(HOLIDAY.getValue());
            assertThat(holidays.getYear(prior).getDays().getLast().getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("元旦", "跨年夜");
            HolidayCalendarVo.Day overlapping = day(initial, "2012-10-01");
            assertThat(overlapping.getEvents()).filteredOn((HolidayCalendarVo.Event e) -> PUBLIC_HOLIDAY.getValue().equals(e.getType()))
                    .extracting(HolidayCalendarVo.Event::getName).containsExactlyInAnyOrder("国庆节", "中秋节");
            assertThat(day(initial, "2012-02-04").getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("立春", "春节", "公司纪念日");
            String eventId = makeupId();
            assertThat(redis.getExpire(KEY)).isPositive();
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND del_flag=?",
                    Integer.class, YEAR, DeleteFlag.ACTIVE.getValue())).isEqualTo(367);
            String id = idOfCrossYearDate();
            assertThat(id).matches("[0-9]+");

            redis.delete(KEY);
            response = null;
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            assertThat(CALLS).hasValue(1);
            assertThat(redis.getExpire(KEY)).isPositive();
            redis.opsForValue().set(KEY, "{broken");
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            assertThat(redis.getExpire(KEY)).isPositive();
            assertThat(CALLS).hasValue(1);
            assertThatThrownBy(() -> holidays.refreshYear(YEAR - 1)).isInstanceOfSatisfying(ServiceException.class,
                    (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_UNPUBLISHED.getValue()));
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_UNAVAILABLE.getValue()));
            response = ORIGINAL.replace("2012-02-10", "2012-02-30");
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
            response = ORIGINAL.replace("2012-10-01", "2012-02-04");
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);

            response = REVISED;
            transactions.executeWithoutResult((TransactionStatus status) -> {
                assertThat(day(holidays.refreshYear(YEAR), "2012-02-04").getDayType()).isEqualTo(WEEKEND.getValue());
                assertThat(eventMapper.selectById(eventId)).isNull();
                assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
                status.setRollbackOnly();
            });
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            redis.delete(KEY);
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);

            HolidayCalendarVo revised = holidays.refreshYear(YEAR);
            assertThat(day(revised, "2012-02-04").getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("立春", "公司纪念日");
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(WEEKEND.getValue());
            assertThat(eventMapper.selectById(eventId)).isNull();
            assertThat(holidays.getYear(YEAR)).isEqualTo(revised);
            assertThat(db.queryForObject("SELECT del_flag FROM sys_holiday WHERE id = ?", String.class, id)).isEqualTo(DeleteFlag.DELETED.getValue());
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND holiday_date='2012-02-04' "
                    + "AND day_type=? AND version=2", Integer.class, YEAR, WEEKEND.getValue())).isOne();
            redis.delete(KEY);
            assertThat(holidays.getYear(YEAR)).isEqualTo(revised);

            response = ORIGINAL;
            assertThat(holidays.refreshYear(YEAR).getDays()).isEqualTo(initial.getDays());
            assertThat(idOfCrossYearDate()).isEqualTo(id);
            assertThat(makeupId()).isEqualTo(eventId);
            SysHolidayEvent restored = eventMapper.selectById(eventId);
            assertThat(restored.getVersion()).isEqualTo(2);
            assertThat(restored.getCreateBy()).isNotBlank();
            assertThat(restored.getUpdateBy()).isNotBlank();
            assertThat(restored.getUpdateTime()).isAfterOrEqualTo(restored.getCreateTime());
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND version=3 AND del_flag=?",
                    Integer.class, YEAR, DeleteFlag.ACTIVE.getValue())).isEqualTo(366);
        } finally {
            db.update("DELETE e FROM sys_holiday_event e JOIN sys_holiday h ON h.id=e.sys_holiday_id WHERE h.schedule_year IN (?,?)", prior, YEAR);
            db.update("DELETE FROM sys_holiday WHERE schedule_year IN (?,?)", prior, YEAR);
            redis.delete(List.of(KEY, previousKey));
        }
    }

    /**
     * 从全年日历中查找指定日期。
     *
     * @param calendar 待检查的日历
     * @param date 目标日期
     * @return 匹配日期的日历条目
     */
    private static HolidayCalendarVo.Day day(HolidayCalendarVo calendar, String date) {
        return calendar.getDays().stream().filter((HolidayCalendarVo.Day d) -> date.equals(d.getDate())).findFirst().orElseThrow();
    }

    /**
     * 查找测试年度未删除的补班事件。
     *
     * @return 补班事件主键
     */
    private String makeupId() {
        return db.queryForObject("SELECT e.id FROM sys_holiday_event e JOIN sys_holiday h ON e.sys_holiday_id=h.id "
                + "WHERE h.schedule_year=? AND e.event_type=? AND e.del_flag=?", String.class, YEAR, MAKEUP.getValue(), DeleteFlag.ACTIVE.getValue());
    }

    /**
     * 查询排班年度覆盖的上一年最后一天的日历记录。
     *
     * @return 跨年日期对应的日历主键
     */
    private String idOfCrossYearDate() {
        return db.queryForObject("SELECT id FROM sys_holiday WHERE schedule_year = ? AND holiday_date = '2011-12-31'",
                String.class, YEAR);
    }
}
