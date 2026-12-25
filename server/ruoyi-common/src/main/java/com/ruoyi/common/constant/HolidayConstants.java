package com.ruoyi.common.constant;

import lombok.experimental.UtilityClass;

import java.time.Duration;
import java.time.ZoneId;

@UtilityClass
public class HolidayConstants {
    /** 只缓存已入库的公告，避免读到切换前仅存在于 Redis 的数据。 */
    public final String CACHE = "holiday:cn:calendar";
    public final Duration CACHE_TTL = Duration.ofDays(1);
    public final String SYNC_PERMISSION = "tool:calendar:sync";
    public final String SYNC_JOB = "holidaySyncJob";
    public final ZoneId TIME_ZONE = ZoneId.of("Asia/Shanghai");
    public final int FIRST_YEAR = 2007;
    public final int MAX_NAME_LENGTH = 100;
    public final int SOLAR_TERMS_PER_YEAR = 24;
    public final String ACTIVE = "0";
    public final String RETIRED = "1";
}
