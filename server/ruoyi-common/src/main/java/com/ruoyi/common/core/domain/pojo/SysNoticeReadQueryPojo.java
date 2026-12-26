package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 列表与导出使用相同的筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeReadQueryPojo {
    private String noticeId;
    private String keyword;
    private String filterUserName;
    private String filterNickName;
    private String filterDeptName;
    private String filterPhonenumber;
    private String beginReadTime;
    private String endReadTime;
    private String filterReadId;
    private String filterUserId;
}
