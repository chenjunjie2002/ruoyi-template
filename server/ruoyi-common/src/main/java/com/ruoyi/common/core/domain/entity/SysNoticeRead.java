package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.util.Date;

/**
 * 公告已读记录表 sys_notice_read
 *
 * @author ruoyi
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_notice_read`", excludeProperty = {"createBy", "createTime", "updateBy", "updateTime", "remark", "delFlag"})
public class SysNoticeRead extends BaseEntity {
    /**
     * 主键
     */
    @TableId(value = "read_id", type = IdType.ASSIGN_ID)
    private String readId;

    /**
     * 公告ID
     */
    @TableField(value = "`notice_id`")
    private String noticeId;

    /**
     * 用户ID
     */
    @TableField(value = "`user_id`")
    private String userId;

    /**
     * 阅读时间
     */
    @TableField(value = "`read_time`")
    private Date readTime;

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("readId", getReadId())
                .append("noticeId", getNoticeId())
                .append("userId", getUserId())
                .append("readTime", getReadTime())
                .toString();
    }

    public static final String COL_READ_ID = "read_id";
    public static final String COL_NOTICE_ID = "notice_id";
    public static final String COL_USER_ID = "user_id";
    public static final String COL_READ_TIME = "read_time";
}
