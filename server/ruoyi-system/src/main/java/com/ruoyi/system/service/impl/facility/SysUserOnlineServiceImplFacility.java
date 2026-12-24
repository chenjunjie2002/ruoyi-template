package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import lombok.experimental.UtilityClass;

import java.util.Date;

@UtilityClass
public class SysUserOnlineServiceImplFacility {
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

    private static boolean contains(String value, String keyword) {
        return StrUtil.isBlank(keyword) || StrUtil.containsIgnoreCase(value, keyword);
    }

    /**
     * 强退用户
     */
}
