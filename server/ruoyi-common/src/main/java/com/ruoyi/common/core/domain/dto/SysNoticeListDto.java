package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 通知公告列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeListDto {
    private String noticeTitle;
    private String noticeType;
    private String createBy;
    private String filterNoticeId;
    private String filterStatus;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterNoticeContent;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
}
