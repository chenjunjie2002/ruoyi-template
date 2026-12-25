package com.ruoyi;

import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysHolidayEventMapper;
import com.ruoyi.system.mapper.SysHolidayMapper;
import com.ruoyi.system.service.ISysHolidayService;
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
    private static final int YEAR = 2024;
    private static final String KEY = CACHE + "::" + YEAR;
    private static final String ORIGINAL = """
            {"year":2024,"days":[{"date":"2023-12-31","name":"元旦","isOffDay":true},
             {"date":"2024-02-04","name":"春节","isOffDay":false},{"date":"2024-02-10","name":"春节","isOffDay":true},
             {"date":"2024-10-01","name":"国庆节、中秋节","isOffDay":true},
             {"date":"2024-10-01","name":"国庆节","isOffDay":true}]}
            """;
    private static final String REVISED = """
            {"year":2024,"days":[{"date":"2024-02-10","name":"春节","isOffDay":true}]}
            """;
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static HttpServer upstream;
    private static volatile String response;

    @Autowired private ISysHolidayService holidays;
    @Autowired private SysHolidayMapper mapper;
    @Autowired private SysHolidayEventMapper eventMapper;
    @Autowired private JdbcTemplate db;
    @Autowired private StringRedisTemplate redis;
    @Autowired private TransactionTemplate transactions;

    @DynamicPropertySource
    static void source(DynamicPropertyRegistry properties) throws IOException {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/2024.json", exchange -> {
            try (exchange) {
                CALLS.incrementAndGet();
                var body = response;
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

    @AfterAll
    static void stopSource() {
        if (upstream != null) {
            upstream.stop(0);
        }
    }

    @Test
    @Transactional(rollbackFor = Exception.class)
    void generatedStatementsAndOptimisticLockUseTheSameRow() {
        var row = new SysHoliday().setScheduleYear(YEAR).setHolidayDate(LocalDate.of(YEAR, 1, 1))
                .setDayType(HOLIDAY.getValue()).setIsWeekend(false).setSyncedAt(LocalDateTime.now()).setVersion(0);
        row.setDelFlag(ACTIVE);
        assertThat(mapper.insertOnDuplicateUpdate(row)).isOne();
        row.setDayType(MAKEUP_WORKDAY.getValue());
        assertThat(mapper.batchInsertOrUpdate(List.of(row))).isPositive();
        var stale = mapper.selectById(row.getId());
        assertThat(stale.getDayType()).isEqualTo(MAKEUP_WORKDAY.getValue());
        assertThat(mapper.updateById(row.setDayType(HOLIDAY.getValue()))).isOne();
        assertThat(mapper.updateById(stale)).isZero();
        assertThat(mapper.deleteById(row.getId())).isOne();
        assertThat(mapper.selectById(row.getId())).isNull();
    }

    @Test
    void storesWholeYearAndRebuildsCacheWithoutDownloading() {
        int prior = YEAR - 1;
        String previousKey = CACHE + "::" + prior;
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year IN (?, ?)",
                Integer.class, prior, YEAR)).isZero();
        assertThat(redis.hasKey(KEY)).isFalse();
        assertThat(redis.hasKey(previousKey)).isFalse();
        try {
            var local = holidays.getYear(YEAR);
            assertThat(local.getSyncedAt()).isNull();
            assertThat(local.getDays()).hasSize(366);
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(WEEKEND.getValue());
            assertThat(local.getDays().stream().flatMap(d -> d.getEvents().stream())
                    .filter(e -> SOLAR_TERM.getValue().equals(e.getType()))).hasSize(SOLAR_TERMS_PER_YEAR);
            var extra = new SysHolidayEvent().setHolidayId(db.queryForObject(
                    "SELECT id FROM sys_holiday WHERE schedule_year=? AND holiday_date='2024-02-04'", String.class, YEAR))
                    .setEventType(CUSTOM.getValue()).setEventName("公司纪念日").setVersion(0);
            eventMapper.insert(extra);
            assertThat(CALLS).hasValue(0);
            response = ORIGINAL;
            var initial = holidays.refreshYear(YEAR);
            assertThat(initial.getDays()).hasSize(366);
            assertThat(initial.getSyncedAt()).isNotBlank();
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(HOLIDAY.getValue());
            assertThat(holidays.getYear(prior).getDays().getLast().getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("元旦", "跨年夜");
            var overlapping = day(initial, "2024-10-01");
            assertThat(overlapping.getEvents()).filteredOn(e -> PUBLIC_HOLIDAY.getValue().equals(e.getType()))
                    .extracting(HolidayCalendarVo.Event::getName).containsExactlyInAnyOrder("国庆节", "中秋节");
            assertThat(day(initial, "2024-02-04").getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("立春", "春节", "公司纪念日");
            var eventId = makeupId();
            assertThat(redis.getExpire(KEY)).isPositive();
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND del_flag='0'",
                    Integer.class, YEAR)).isEqualTo(367);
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
                    ex -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_UNPUBLISHED.getValue()));
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    ex -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_UNAVAILABLE.getValue()));
            response = ORIGINAL.replace("2024-02-10", "2024-02-30");
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    ex -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
            response = ORIGINAL.replace("2024-10-01", "2024-02-04");
            assertThatThrownBy(() -> holidays.refreshYear(YEAR)).isInstanceOfSatisfying(ServiceException.class,
                    ex -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);

            response = REVISED;
            transactions.executeWithoutResult(status -> {
                assertThat(day(holidays.refreshYear(YEAR), "2024-02-04").getDayType()).isEqualTo(WEEKEND.getValue());
                assertThat(eventMapper.selectById(eventId)).isNull();
                assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
                status.setRollbackOnly();
            });
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);
            redis.delete(KEY);
            assertThat(holidays.getYear(YEAR)).isEqualTo(initial);

            var revised = holidays.refreshYear(YEAR);
            assertThat(day(revised, "2024-02-04").getEvents()).extracting(HolidayCalendarVo.Event::getName)
                    .containsExactlyInAnyOrder("立春", "公司纪念日");
            assertThat(holidays.getYear(prior).getDays().getLast().getDayType()).isEqualTo(WEEKEND.getValue());
            assertThat(eventMapper.selectById(eventId)).isNull();
            assertThat(holidays.getYear(YEAR)).isEqualTo(revised);
            assertThat(db.queryForObject("SELECT del_flag FROM sys_holiday WHERE id = ?", String.class, id)).isEqualTo("1");
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND holiday_date='2024-02-04' "
                    + "AND day_type=1 AND version=2", Integer.class, YEAR)).isOne();
            redis.delete(KEY);
            assertThat(holidays.getYear(YEAR)).isEqualTo(revised);

            response = ORIGINAL;
            assertThat(holidays.refreshYear(YEAR).getDays()).isEqualTo(initial.getDays());
            assertThat(idOfCrossYearDate()).isEqualTo(id);
            assertThat(makeupId()).isEqualTo(eventId);
            assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_holiday WHERE schedule_year = ? AND version=3 AND del_flag='0'",
                    Integer.class, YEAR)).isEqualTo(366);
        } finally {
            db.update("DELETE e FROM sys_holiday_event e JOIN sys_holiday h ON h.id=e.holiday_id WHERE h.schedule_year IN (?,?)", prior, YEAR);
            db.update("DELETE FROM sys_holiday WHERE schedule_year IN (?,?)", prior, YEAR);
            redis.delete(List.of(KEY, previousKey));
        }
    }

    private static HolidayCalendarVo.Day day(HolidayCalendarVo calendar, String date) {
        return calendar.getDays().stream().filter(d -> date.equals(d.getDate())).findFirst().orElseThrow();
    }

    private String makeupId() {
        return db.queryForObject("SELECT e.id FROM sys_holiday_event e JOIN sys_holiday h ON e.holiday_id=h.id "
                + "WHERE h.schedule_year=? AND e.event_type=? AND e.del_flag='0'", String.class, YEAR, MAKEUP.getValue());
    }

    private String idOfCrossYearDate() {
        return db.queryForObject("SELECT id FROM sys_holiday WHERE schedule_year = ? AND holiday_date = '2023-12-31'",
                String.class, YEAR);
    }
}
