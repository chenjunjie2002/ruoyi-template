package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 已读用户列表筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysNoticeReadListDto extends BasePageDto {
    @NotBlank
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
