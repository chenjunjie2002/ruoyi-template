package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.dto.SysLogininforExportDto;
import com.ruoyi.common.core.domain.dto.SysLogininforListDto;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.pojo.SysLogininforExportPojo;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import com.ruoyi.common.core.domain.vo.SysLogininforListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysLogininforConverter {

    public SysLogininforQueryPojo sysLogininforListDtoToSysLogininforQueryPojo(SysLogininforListDto source) {
        SysLogininforQueryPojo result = new SysLogininforQueryPojo();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterInfoId(source.getFilterInfoId());
        result.setFilterLoginLocation(source.getFilterLoginLocation());
        result.setFilterOs(source.getFilterOs());
        result.setFilterBrowser(source.getFilterBrowser());
        result.setFilterMsg(source.getFilterMsg());
        result.setBeginLoginTime(source.getBeginLoginTime());
        result.setEndLoginTime(source.getEndLoginTime());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    public SysLogininforQueryPojo sysLogininforExportDtoToSysLogininforQueryPojo(SysLogininforExportDto source) {
        SysLogininforQueryPojo result = new SysLogininforQueryPojo();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterInfoId(source.getFilterInfoId());
        result.setFilterLoginLocation(source.getFilterLoginLocation());
        result.setFilterOs(source.getFilterOs());
        result.setFilterBrowser(source.getFilterBrowser());
        result.setFilterMsg(source.getFilterMsg());
        result.setBeginLoginTime(source.getBeginLoginTime());
        result.setEndLoginTime(source.getEndLoginTime());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    public SysLogininforListVo sysLogininforToSysLogininforListVo(SysLogininfor source) {
        if (source == null) {
            return null;
        }
        SysLogininforListVo result = new SysLogininforListVo();
        result.setInfoId(source.getId());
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

    public SysLogininforExportPojo sysLogininforToSysLogininforExportPojo(SysLogininfor source) {
        SysLogininforExportPojo row = new SysLogininforExportPojo();
        row.setInfoId(source.getId());
        row.setUserName(source.getUserName());
        row.setStatus(Constants.SUCCESS.equals(source.getStatus()) ? "成功" : "失败");
        row.setIpaddr(source.getIpaddr());
        row.setLoginLocation(source.getLoginLocation());
        row.setBrowser(source.getBrowser());
        row.setOs(source.getOs());
        row.setMsg(source.getMsg());
        row.setLoginTime(source.getLoginTime());
        return row;
    }
}
