package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 年度节假日与工作日安排
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_holiday`")
public class SysHoliday extends BaseEntity implements Serializable {
    /**
     * 主键（字符串雪花编号）
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32,message = "主键（字符串雪花编号）最大长度要小于 32")
    @NotBlank(message = "主键（字符串雪花编号）不能为空")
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
     * 日期类型（0工作日 1周末休息 2放假 3调休上班）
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

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField(value = "`version`")
    @NotNull(message = "乐观锁版本号不能为null")
    private Integer version;

    public static final String COL_ID = "id";

    public static final String COL_SCHEDULE_YEAR = "schedule_year";

    public static final String COL_HOLIDAY_DATE = "holiday_date";

    public static final String COL_DAY_TYPE = "day_type";

    public static final String COL_IS_WEEKEND = "is_weekend";

    public static final String COL_SYNCED_AT = "synced_at";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_VERSION = "version";

    public static final String COL_REMARK = "remark";
}
