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
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 每日节假日、节气和调休明细
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_holiday_event`")
public class SysHolidayEvent extends BaseEntity implements Serializable {
    /**
     * 主键（字符串雪花编号）
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32,message = "主键（字符串雪花编号）最大长度要小于 32")
    @NotBlank(message = "主键（字符串雪花编号）不能为空")
    private String id;

    /**
     * 日期主键，关联 sys_holiday.id
     */
    @TableField(value = "`holiday_id`")
    @Size(max = 32,message = "日期主键，关联 sys_holiday.id最大长度要小于 32")
    @NotBlank(message = "日期主键，关联 sys_holiday.id不能为空")
    private String holidayId;

    /**
     * 类型（0法定放假 1传统节日 2公历节日 3节气 4纪念日 5自定义 6调休上班）
     */
    @TableField(value = "`event_type`")
    @NotNull(message = "类型（0法定放假 1传统节日 2公历节日 3节气 4纪念日 5自定义 6调休上班）不能为null")
    private Integer eventType;

    /**
     * 单个节日、节气或调休名称
     */
    @TableField(value = "`event_name`")
    @Size(max = 100,message = "单个节日、节气或调休名称最大长度要小于 100")
    @NotBlank(message = "单个节日、节气或调休名称不能为空")
    private String eventName;

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField(value = "`version`")
    @NotNull(message = "乐观锁版本号不能为null")
    private Integer version;

    public static final String COL_ID = "id";

    public static final String COL_HOLIDAY_ID = "holiday_id";

    public static final String COL_EVENT_TYPE = "event_type";

    public static final String COL_EVENT_NAME = "event_name";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_VERSION = "version";

    public static final String COL_REMARK = "remark";
}
