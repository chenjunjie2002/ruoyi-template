package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.vo.SysUserOnlineListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysUserOnlineConverter {

    public SysUserOnlineListVo sysUserOnlineToSysUserOnlineListVo(SysUserOnline source) {
        if (source == null) {
            return null;
        }
        SysUserOnlineListVo result = new SysUserOnlineListVo();
        result.setTokenId(source.getTokenId());
        result.setDeptName(source.getDeptName());
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setLoginLocation(source.getLoginLocation());
        result.setBrowser(source.getBrowser());
        result.setOs(source.getOs());
        result.setLoginTime(source.getLoginTime());
        return result;
    }
}
