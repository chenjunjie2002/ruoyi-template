package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysNoticeReadListDto;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysNoticeReadConverter {

    public SysNoticeRead sysNoticeReadListDtoToSysNoticeRead(SysNoticeReadListDto source) {
        SysNoticeRead result = new SysNoticeRead();
        result.setNoticeId(source.getNoticeId());
        result.setSearchValue(source.getSearchValue());
        result.getParams().put(SysNoticeReadListDto.Fields.filterUserName, source.getFilterUserName());
        result.getParams().put(SysNoticeReadListDto.Fields.filterNickName, source.getFilterNickName());
        result.getParams().put(SysNoticeReadListDto.Fields.filterDeptName, source.getFilterDeptName());
        result.getParams().put(SysNoticeReadListDto.Fields.filterPhonenumber, source.getFilterPhonenumber());
        result.getParams().put(SysNoticeReadListDto.Fields.beginReadTime, source.getBeginReadTime());
        result.getParams().put(SysNoticeReadListDto.Fields.endReadTime, source.getEndReadTime());
        result.getParams().put(SysNoticeReadListDto.Fields.filterReadId, source.getFilterReadId());
        result.getParams().put(SysNoticeReadListDto.Fields.filterUserId, source.getFilterUserId());
        return result;
    }
}
