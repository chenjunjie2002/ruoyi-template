package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 一名已读用户的资料及阅读时间。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeReadUserVo {
    /**
     * 阅读记录编号
     *
     * @required
     * @NotNull
     */
    private String readId;
    /**
     * 用户编号
     *
     * @required
     * @NotNull
     */
    private String userId;
    /**
     * 用户登录账号
     *
     * @required
     * @NotNull
     */
    private String userName;
    /**
     * 用户昵称
     *
     * @required
     * @NotNull
     */
    private String nickName;
    /**
     * 部门名称
     *
     * @required
     * @Nullable
     */
    private String deptName;
    /**
     * 手机号码
     *
     * @required
     * @Nullable
     */
    private String phonenumber;
    /**
     * 用户阅读公告的时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date readTime;
}
