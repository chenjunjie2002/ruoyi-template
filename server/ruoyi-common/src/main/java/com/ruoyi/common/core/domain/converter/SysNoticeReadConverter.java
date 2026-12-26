package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysNoticeReadListDto;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysNoticeReadConverter {

    public SysNoticeReadQueryPojo sysNoticeReadListDtoToSysNoticeReadQueryPojo(SysNoticeReadListDto source) {
        SysNoticeReadQueryPojo result = new SysNoticeReadQueryPojo();
        result.setNoticeId(source.getNoticeId());
        result.setKeyword(source.getKeyword());
        result.setFilterUserName(source.getFilterUserName());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptName(source.getFilterDeptName());
        result.setFilterPhonenumber(source.getFilterPhonenumber());
        result.setBeginReadTime(source.getBeginReadTime());
        result.setEndReadTime(source.getEndReadTime());
        result.setFilterReadId(source.getFilterReadId());
        result.setFilterUserId(source.getFilterUserId());
        return result;
    }
}
