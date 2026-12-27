package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.vo.SysUserOnlineListVo;
import lombok.experimental.UtilityClass;

/** 将在线会话转换为在线用户列表项。 */
@UtilityClass
public class SysUserOnlineConverter {

    /**
     * 提取在线会话列表所需的展示字段。
     *
     * @param source 在线会话实体
     * @return 在线会话列表项，源对象为空时返回 null
     */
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
