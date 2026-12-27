package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import lombok.experimental.UtilityClass;

import java.util.Date;

/** 按登录时间和会话属性筛选在线用户。 */
@UtilityClass
public class SysUserOnlineServiceImplFacility {
    /**
     * 按登录时间范围和会话属性匹配在线用户，结束时间包含整秒。
     *
     * @param session 待检查的在线会话
     * @param filter 登录时间范围及各字段的关键字
     * @return 所有已填写的条件均匹配时返回 true
     */
    public static boolean matchesSession(SysUserOnline session, SysUserOnlineListDto filter) {
        if (session == null) {
            return false;
        }
        Long loginTime = session.getLoginTime();
        Date begin = filter.getBeginLoginTime();
        Date end = filter.getEndLoginTime();
        if (begin != null && (loginTime == null || loginTime < begin.getTime())) {
            return false;
        }
        if (end != null && (loginTime == null || loginTime >= end.getTime() + DateUnit.SECOND.getMillis())) {
            return false;
        }
        return contains(session.getTokenId(), filter.getTokenId())
                && contains(session.getUserName(), filter.getUserName())
                && contains(session.getDeptName(), filter.getDeptName())
                && contains(session.getIpaddr(), filter.getIpaddr())
                && contains(session.getLoginLocation(), filter.getLoginLocation())
                && contains(session.getOs(), filter.getOs())
                && contains(session.getBrowser(), filter.getBrowser());
    }

    /**
     * 对会话字段进行忽略大小写的子串匹配。
     *
     * @param value 字段原值
     * @param keyword 筛选关键字
     * @return 关键字为空白或字段包含关键字时返回 true
     */
    private static boolean contains(String value, String keyword) {
        return StrUtil.isBlank(keyword) || StrUtil.containsIgnoreCase(value, keyword);
    }

}
