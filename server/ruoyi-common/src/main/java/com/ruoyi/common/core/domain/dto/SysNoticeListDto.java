package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 通知公告列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysNoticeListDto extends BasePageDto {
    /** 通知公告标题关键字 */
    private String noticeTitle;
    /**
     * 公告类型
     *
     * @see com.ruoyi.common.enums.NoticeType
     */
    private String noticeType;
    /** 创建人账号 */
    private String createBy;
    /** 通知公告编号 */
    private String filterNoticeId;
    /**
     * 公告状态
     *
     * @see com.ruoyi.common.enums.NoticeStatus
     */
    private String filterStatus;
    /** 创建起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginCreateTime;
    /** 创建截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endCreateTime;
    /** 公告正文关键字 */
    private String filterNoticeContent;
    /** 最后修改人账号关键字 */
    private String filterUpdateBy;
    /** 最后修改起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginUpdateTime;
    /** 最后修改截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endUpdateTime;
    /** 备注关键字 */
    private String filterRemark;
}
