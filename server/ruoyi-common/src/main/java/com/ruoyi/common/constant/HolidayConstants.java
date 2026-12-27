package com.ruoyi.common.constant;

import lombok.experimental.UtilityClass;

import java.time.Duration;
import java.time.ZoneId;

/** 节假日日历支持的年份、缓存和同步配置。 */
@UtilityClass
public class HolidayConstants {
    /** 只缓存已入库的公告，避免读到切换前仅存在于 Redis 的数据。 */
    public final String CACHE = "holiday:cn:calendar";
    /** 年度日历缓存的有效时长 */
    public final Duration CACHE_TTL = Duration.ofDays(1);
    /** 手动同步年度放假与补班公告所需的权限 */
    public final String SYNC_PERMISSION = "tool:calendar:sync";
    /** 调度平台调用节假日同步任务的处理器名称 */
    public final String SYNC_JOB = "holidaySyncJob";
    /** 计算年度边界和同步时间使用的时区 */
    public final ZoneId TIME_ZONE = ZoneId.of("Asia/Shanghai");
    /** 允许查询与同步的最早公历年份 */
    public final int FIRST_YEAR = 2007;
    /** 单个节日或调休事件名称的最大字符数 */
    public final int MAX_NAME_LENGTH = 100;
    /** 校验年度节气数据完整性所需的节气数量 */
    public final int SOLAR_TERMS_PER_YEAR = 24;
}
