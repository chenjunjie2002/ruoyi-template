package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 公告已读用户查询使用的内部筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeReadQueryPojo {
    /** 通知公告编号 */
    private String noticeId;
    /** 账号或昵称关键字，匹配任一即可 */
    private String keyword;
    /** 用户登录账号关键字 */
    private String filterUserName;
    /** 用户昵称关键字 */
    private String filterNickName;
    /** 部门名称关键字 */
    private String filterDeptName;
    /** 手机号码关键字 */
    private String filterPhonenumber;
    /** 阅读起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginReadTime;
    /** 阅读截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endReadTime;
    /** 阅读记录编号 */
    private String filterReadId;
    /** 精确匹配的用户编号 */
    private String filterUserId;
}
