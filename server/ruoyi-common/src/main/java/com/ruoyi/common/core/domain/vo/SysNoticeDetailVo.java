package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 通知公告详情。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeDetailVo {
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
    /**
     * 通知公告编号
     *
     * @required
     * @NotNull
     */
    private String noticeId;
    /**
     * 通知公告标题
     *
     * @required
     * @NotNull
     */
    private String noticeTitle;
    /**
     * 公告类型
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.NoticeType
     */
    private String noticeType;
    /**
     * 公告正文，支持富文本 HTML
     *
     * @required
     * @Nullable
     */
    private String noticeContent;
    /**
     * 公告状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.NoticeStatus
     */
    private String status;
    /**
     * 创建人账号
     *
     * @required
     * @NotNull
     */
    private String createBy;
    /**
     * 创建时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 最后修改人账号
     *
     * @required
     * @NotNull
     */
    private String updateBy;
    /**
     * 最后修改时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /**
     * 备注
     *
     * @required
     * @Nullable
     */
    private String remark;
}
