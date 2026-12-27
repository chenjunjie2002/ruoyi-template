package com.ruoyi.common.utils;

import org.apache.commons.lang3.time.DateFormatUtils;

import java.lang.management.ManagementFactory;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.util.Date;

/**
 * 时间工具类
 *
 * @author ruoyi
 */
@SuppressWarnings("deprecation")
public class DateUtils extends org.apache.commons.lang3.time.DateUtils {
    /** 四位年份格式。 */
    public static String YYYY = "yyyy";

    /** 连字符分隔的年月格式。 */
    public static String YYYY_MM = "yyyy-MM";

    /** 连字符分隔的年月日格式。 */
    public static String YYYY_MM_DD = "yyyy-MM-dd";

    /** 精确到秒且无分隔符的时间格式。 */
    public static String YYYYMMDDHHMMSS = "yyyyMMddHHmmss";

    /** 包含日期及二十四小时制时分秒的时间格式。 */
    public static String YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";

    /** 解析日期文本时依次尝试的格式。 */
    private static String[] parsePatterns = {
            "yyyy-MM-dd", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM",
            "yyyy/MM/dd", "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd HH:mm", "yyyy/MM",
            "yyyy.MM.dd", "yyyy.MM.dd HH:mm:ss", "yyyy.MM.dd HH:mm", "yyyy.MM"};

    /**
     * 读取当前时刻。
     *
     * @return 系统当前时间
     */
    public static Date getNowDate() {
        return new Date();
    }

    /**
     * 按日期格式返回今天的公历日期。
     *
     * @return yyyy-MM-dd 格式的日期
     */
    public static String getDate() {
        return dateTimeNow(YYYY_MM_DD);
    }

    /**
     * 将当前时间格式化到秒。
     *
     * @return yyyy-MM-dd HH:mm:ss 格式的时间
     */
    public static final String getTime() {
        return dateTimeNow(YYYY_MM_DD_HH_MM_SS);
    }

    /**
     * 将当前时间转换为连续数字。
     *
     * @return yyyyMMddHHmmss 格式的时间
     */
    public static final String dateTimeNow() {
        return dateTimeNow(YYYYMMDDHHMMSS);
    }

    /**
     * 按指定格式输出当前时间。
     *
     * @param format 日期时间格式
     * @return 格式化后的当前时间
     */
    public static final String dateTimeNow(final String format) {
        return parseDateToStr(format, new Date());
    }

    /**
     * 将指定时刻转换为公历日期。
     *
     * @param date 待格式化的时间
     * @return yyyy-MM-dd 格式的日期
     */
    public static final String dateTime(final Date date) {
        return parseDateToStr(YYYY_MM_DD, date);
    }

    /**
     * 按指定模板格式化日期时间。
     *
     * @param format 日期时间格式
     * @param date 待格式化的时间
     * @return 格式化后的文本
     */
    public static final String parseDateToStr(final String format, final Date date) {
        return new SimpleDateFormat(format).format(date);
    }

    /**
     * 按指定模板解析日期文本，解析异常转为运行时异常。
     *
     * @param format 日期时间格式
     * @param ts 待解析的文本
     * @return 解析后的时间
     */
    public static final Date dateTime(final String format, final String ts) {
        try {
            return new SimpleDateFormat(format).parse(ts);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 生成当天的分层目录名。
     *
     * @return yyyy/MM/dd 格式的相对路径
     */
    public static final String datePath() {
        Date now = new Date();
        return DateFormatUtils.format(now, "yyyy/MM/dd");
    }

    /**
     * 生成当天的紧凑日期标识。
     *
     * @return yyyyMMdd 格式的日期
     */
    public static final String dateTime() {
        Date now = new Date();
        return DateFormatUtils.format(now, "yyyyMMdd");
    }

    /**
     * 依次尝试预设格式解析日期。
     *
     * @param str 可转换为日期文本的对象
     * @return 解析后的时间，输入为空或无法解析时为 null
     */
    public static Date parseDate(Object str) {
        if (str == null) {
            return null;
        }
        try {
            return parseDate(str.toString(), parsePatterns);
        } catch (ParseException e) {
            return null;
        }
    }

    /**
     * 从运行时管理接口读取当前 JVM 的启动时间。
     *
     * @return 本次进程的启动时刻
     */
    public static Date getServerStartDate() {
        long time = ManagementFactory.getRuntimeMXBean().getStartTime();
        return new Date(time);
    }

    /**
     * 按两个时刻的毫秒差计算完整的 24 小时数。
     *
     * @param date1 第一个时刻
     * @param date2 第二个时刻
     * @return 相差的整天数，始终取绝对值
     */
    public static int differentDaysByMillisecond(Date date1, Date date2) {
        return Math.abs((int) ((date2.getTime() - date1.getTime()) / (1000 * 3600 * 24)));
    }

    /**
     * 计算时间差
     *
     * @param endDate   最后时间
     * @param startTime 开始时间
     * @return 时间差（天/小时/分钟）
     */
    public static String timeDistance(Date endDate, Date startTime) {
        long nd = 1000 * 24 * 60 * 60;
        long nh = 1000 * 60 * 60;
        long nm = 1000 * 60;
        // long ns = 1000;
        // 获得两个时间的毫秒时间差异
        long diff = endDate.getTime() - startTime.getTime();
        // 计算差多少天
        long day = diff / nd;
        // 计算差多少小时
        long hour = diff % nd / nh;
        // 计算差多少分钟
        long min = diff % nd % nh / nm;
        // 计算差多少秒//输出结果
        // long sec = diff % nd % nh % nm / ns;
        return day + "天" + hour + "小时" + min + "分钟";
    }

    /**
     * 按系统默认时区转换本地日期时间。
     *
     * @param temporalAccessor 不带时区的本地日期时间
     * @return 对应时刻的日期对象
     */
    public static Date toDate(LocalDateTime temporalAccessor) {
        ZonedDateTime zdt = temporalAccessor.atZone(ZoneId.systemDefault());
        return Date.from(zdt.toInstant());
    }

    /**
     * 将本地日期转换为系统默认时区当天零点。
     *
     * @param temporalAccessor 本地日期
     * @return 当天零点对应的日期对象
     */
    public static Date toDate(LocalDate temporalAccessor) {
        LocalDateTime localDateTime = LocalDateTime.of(temporalAccessor, LocalTime.of(0, 0, 0));
        ZonedDateTime zdt = localDateTime.atZone(ZoneId.systemDefault());
        return Date.from(zdt.toInstant());
    }
}
