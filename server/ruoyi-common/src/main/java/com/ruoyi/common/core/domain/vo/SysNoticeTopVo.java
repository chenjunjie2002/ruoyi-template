package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;
import java.util.List;

/** 首页公告摘要列表和本次列表内的未读条数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeTopVo {
    /** 最新的正常公告摘要，按创建时间倒序，最多 5 条 */
    private List<NoticeVo> notices;
    /** 本次返回的公告中当前用户未读的条数 */
    private long unreadCount;

    /** 带当前用户已读标记的公告摘要。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class NoticeVo {
        /** 通知公告编号 */
        private String noticeId;
        /** 通知公告标题 */
        private String noticeTitle;
        /**
         * 公告类型
         *
         * @see com.ruoyi.common.enums.NoticeType
         */
        private String noticeType;
        /**
         * 公告状态
         *
         * @see com.ruoyi.common.enums.NoticeStatus
         */
        private String status;
        /** 创建人账号 */
        private String createBy;
        /** 创建时间 */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        /** 当前用户是否已读 */
        private Boolean isRead;
    }
}
