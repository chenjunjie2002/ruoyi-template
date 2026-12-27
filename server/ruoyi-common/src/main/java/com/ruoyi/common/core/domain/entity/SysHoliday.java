package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 年度节假日与工作日安排
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_holiday`")
public class SysHoliday extends BaseEntity {
    /**
     * 主键（字符串雪花编号）
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "主键（字符串雪花编号）最大长度要小于 32")
    private String id;

    /**
     * 公告年度
     */
    @TableField(value = "`schedule_year`")
    @NotNull(message = "公告年度不能为null")
    private Integer scheduleYear;

    /**
     * 公历日期
     */
    @TableField(value = "`holiday_date`")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @NotNull(message = "公历日期不能为null")
    private LocalDate holidayDate;

    /**
     * 当日的工作或休息安排
     *
     * @see com.ruoyi.common.enums.HolidayDayType
     */
    @TableField(value = "`day_type`")
    @NotNull(message = "日期类型（0工作日 1周末休息 2放假 3调休上班）不能为null")
    private Integer dayType;

    /**
     * 公历是否周六或周日，与放假及补班独立
     */
    @TableField(value = "`is_weekend`")
    @NotNull(message = "公历是否周六或周日，与放假及补班独立不能为null")
    private Boolean isWeekend;

    /**
     * 公告同步时间（北京时间），空表示仅生成了本地历法
     */
    @TableField(value = "`synced_at`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime syncedAt;

    /** 主键对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 公告年度对应的数据库列名 */
    public static final String COL_SCHEDULE_YEAR = "schedule_year";
    /** 公历日期对应的数据库列名 */
    public static final String COL_HOLIDAY_DATE = "holiday_date";
    /** 日期类型对应的数据库列名 */
    public static final String COL_DAY_TYPE = "day_type";
    /** 公历是否周六或周日对应的数据库列名 */
    public static final String COL_IS_WEEKEND = "is_weekend";
    /** 公告同步时间对应的数据库列名 */
    public static final String COL_SYNCED_AT = "synced_at";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
}