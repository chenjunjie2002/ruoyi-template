package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.xss.Xss;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 新增通知公告。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysNoticeCreateDto {
    /** 通知公告标题 */
    @Xss(message = "公告标题不能包含脚本字符")
    @NotBlank(message = "公告标题不能为空")
    @Size(min = 0, max = 50, message = "公告标题不能超过50个字符")
    private String noticeTitle;
    /**
     * 公告类型
     *
     * @see com.ruoyi.common.enums.NoticeType
     */
    private String noticeType;
    /** 公告正文，支持富文本 HTML */
    private String noticeContent;
    /**
     * 公告状态
     *
     * @see com.ruoyi.common.enums.NoticeStatus
     */
    private String status;
    /** 备注 */
    private String remark;
}
