package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysLogininforExportDto;
import com.ruoyi.common.core.domain.dto.SysLogininforListDto;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.vo.SysLogininforListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysLogininforConverter {

    public SysLogininfor sysLogininforListDtoToSysLogininfor(SysLogininforListDto source) {
        SysLogininfor result = new SysLogininfor();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.getParams().put(SysLogininforListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysLogininforListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysLogininforListDto.Fields.filterInfoId, source.getFilterInfoId());
        result.getParams().put(SysLogininforListDto.Fields.filterLoginLocation, source.getFilterLoginLocation());
        result.getParams().put(SysLogininforListDto.Fields.filterOs, source.getFilterOs());
        result.getParams().put(SysLogininforListDto.Fields.filterBrowser, source.getFilterBrowser());
        result.getParams().put(SysLogininforListDto.Fields.filterMsg, source.getFilterMsg());
        result.getParams().put(SysLogininforListDto.Fields.beginLoginTime, source.getBeginLoginTime());
        result.getParams().put(SysLogininforListDto.Fields.endLoginTime, source.getEndLoginTime());
        return result;
    }

    public SysLogininfor sysLogininforExportDtoToSysLogininfor(SysLogininforExportDto source) {
        SysLogininfor result = new SysLogininfor();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.getParams().put(SysLogininforExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysLogininforExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysLogininforExportDto.Fields.filterInfoId, source.getFilterInfoId());
        result.getParams().put(SysLogininforExportDto.Fields.filterLoginLocation, source.getFilterLoginLocation());
        result.getParams().put(SysLogininforExportDto.Fields.filterOs, source.getFilterOs());
        result.getParams().put(SysLogininforExportDto.Fields.filterBrowser, source.getFilterBrowser());
        result.getParams().put(SysLogininforExportDto.Fields.filterMsg, source.getFilterMsg());
        result.getParams().put(SysLogininforExportDto.Fields.beginLoginTime, source.getBeginLoginTime());
        result.getParams().put(SysLogininforExportDto.Fields.endLoginTime, source.getEndLoginTime());
        return result;
    }

    public SysLogininforListVo sysLogininforToSysLogininforListVo(SysLogininfor source) {
        if (source == null) {
            return null;
        }
        SysLogininforListVo result = new SysLogininforListVo();
        result.setInfoId(source.getInfoId());
        result.setUserName(source.getUserName());
        result.setStatus(source.getStatus());
        result.setIpaddr(source.getIpaddr());
        result.setLoginLocation(source.getLoginLocation());
        result.setBrowser(source.getBrowser());
        result.setOs(source.getOs());
        result.setMsg(source.getMsg());
        result.setLoginTime(source.getLoginTime());
        return result;
    }
}
