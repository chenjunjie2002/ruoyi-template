package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.dto.SysOperLogListDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.vo.SysOperLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysOperLogListVo;
import com.ruoyi.common.core.domain.vo.SysOperLogTraceVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysOperLogConverter {

    public SysOperLog sysOperLogListDtoToSysOperLog(SysOperLogListDto sysOperLogListDto) {
        SysOperLog result = new SysOperLog();
        result.setTraceId(sysOperLogListDto.getTraceId());
        result.setLogSource(sysOperLogListDto.getLogSource());
        result.setClearable(sysOperLogListDto.getClearable());
        result.setChangeEventId(sysOperLogListDto.getChangeEventId());
        result.setOperIp(sysOperLogListDto.getOperIp());
        result.setTitle(sysOperLogListDto.getTitle());
        result.setOperName(sysOperLogListDto.getOperName());
        result.setBusinessType(sysOperLogListDto.getBusinessType());
        result.setBusinessTypes(sysOperLogListDto.getBusinessTypes());
        result.setStatus(sysOperLogListDto.getStatus());
        result.setParams(sysOperLogListDto.getParams());
        return result;
    }

    public SysOperLog sysOperLogExportDtoToSysOperLog(SysOperLogExportDto sysOperLogExportDto) {
        SysOperLog result = new SysOperLog();
        result.setTraceId(sysOperLogExportDto.getTraceId());
        result.setLogSource(sysOperLogExportDto.getLogSource());
        result.setClearable(sysOperLogExportDto.getClearable());
        result.setChangeEventId(sysOperLogExportDto.getChangeEventId());
        result.setOperIp(sysOperLogExportDto.getOperIp());
        result.setTitle(sysOperLogExportDto.getTitle());
        result.setOperName(sysOperLogExportDto.getOperName());
        result.setBusinessType(sysOperLogExportDto.getBusinessType());
        result.setBusinessTypes(sysOperLogExportDto.getBusinessTypes());
        result.setStatus(sysOperLogExportDto.getStatus());
        result.setParams(sysOperLogExportDto.getParams());
        return result;
    }

    public SysOperLogListVo sysOperLogToSysOperLogListVo(SysOperLog sysOperLog) {
        SysOperLogListVo result = new SysOperLogListVo();
        result.setOperId(sysOperLog.getOperId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentOperId());
        result.setPreviousOperId(sysOperLog.getPreviousOperId());
        result.setLogSource(sysOperLog.getLogSource());
        result.setServiceName(sysOperLog.getServiceName());
        result.setStatus(sysOperLog.getStatus());
        result.setOperTime(sysOperLog.getOperTime());
        result.setCostTime(sysOperLog.getCostTime());
        result.setTitle(sysOperLog.getTitle());
        result.setMethod(sysOperLog.getMethod());
        result.setHttpStatus(sysOperLog.getHttpStatus());
        result.setBusinessCode(sysOperLog.getBusinessCode());
        result.setClearable(sysOperLog.getClearable());
        result.setChangeEventId(sysOperLog.getChangeEventId());
        result.setBusinessType(sysOperLog.getBusinessType());
        result.setOperatorType(sysOperLog.getOperatorType());
        result.setOperName(sysOperLog.getOperName());
        result.setDeptName(sysOperLog.getDeptName());
        result.setOperUrl(sysOperLog.getOperUrl());
        result.setOperIp(sysOperLog.getOperIp());
        result.setOperLocation(sysOperLog.getOperLocation());
        result.setRequestMethod(sysOperLog.getRequestMethod());
        return result;
    }

    public SysOperLogDetailVo sysOperLogToSysOperLogDetailVo(SysOperLog sysOperLog) {
        SysOperLogDetailVo result = new SysOperLogDetailVo();
        result.setOperId(sysOperLog.getOperId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentOperId());
        result.setPreviousOperId(sysOperLog.getPreviousOperId());
        result.setLogSource(sysOperLog.getLogSource());
        result.setServiceName(sysOperLog.getServiceName());
        result.setStatus(sysOperLog.getStatus());
        result.setOperTime(sysOperLog.getOperTime());
        result.setCostTime(sysOperLog.getCostTime());
        result.setTitle(sysOperLog.getTitle());
        result.setMethod(sysOperLog.getMethod());
        result.setHttpStatus(sysOperLog.getHttpStatus());
        result.setBusinessCode(sysOperLog.getBusinessCode());
        result.setClearable(sysOperLog.getClearable());
        result.setChangeEventId(sysOperLog.getChangeEventId());
        result.setBusinessType(sysOperLog.getBusinessType());
        result.setOperatorType(sysOperLog.getOperatorType());
        result.setOperName(sysOperLog.getOperName());
        result.setDeptName(sysOperLog.getDeptName());
        result.setOperUrl(sysOperLog.getOperUrl());
        result.setOperIp(sysOperLog.getOperIp());
        result.setOperLocation(sysOperLog.getOperLocation());
        result.setRequestMethod(sysOperLog.getRequestMethod());
        result.setOperParam(sysOperLog.getOperParam());
        result.setRequestHeaders(sysOperLog.getRequestHeaders());
        result.setRequestBody(sysOperLog.getRequestBody());
        result.setResponseHeaders(sysOperLog.getResponseHeaders());
        result.setJsonResult(sysOperLog.getJsonResult());
        result.setErrorMsg(sysOperLog.getErrorMsg());
        return result;
    }

    public SysOperLogTraceVo sysOperLogToSysOperLogTraceVo(SysOperLog sysOperLog) {
        SysOperLogTraceVo result = new SysOperLogTraceVo();
        result.setOperId(sysOperLog.getOperId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentOperId());
        result.setPreviousOperId(sysOperLog.getPreviousOperId());
        result.setLogSource(sysOperLog.getLogSource());
        result.setServiceName(sysOperLog.getServiceName());
        result.setStatus(sysOperLog.getStatus());
        result.setOperTime(sysOperLog.getOperTime());
        result.setCostTime(sysOperLog.getCostTime());
        result.setTitle(sysOperLog.getTitle());
        result.setMethod(sysOperLog.getMethod());
        result.setHttpStatus(sysOperLog.getHttpStatus());
        result.setBusinessCode(sysOperLog.getBusinessCode());
        result.setClearable(sysOperLog.getClearable());
        return result;
    }
}
