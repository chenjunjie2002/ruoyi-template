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

    public SysOperLog sysOperLogListDtoToSysOperLog(SysOperLogListDto source) {
        SysOperLog result = new SysOperLog();
        result.setTraceId(source.getTraceId());
        result.setLogSource(source.getLogSource());
        result.setClearable(source.getClearable());
        result.setChangeEventId(source.getChangeEventId());
        result.setOperIp(source.getOperIp());
        result.setTitle(source.getTitle());
        result.setOperName(source.getOperName());
        result.setBusinessType(source.getBusinessType());
        result.setBusinessTypes(source.getBusinessTypes());
        result.setStatus(source.getStatus());
        result.getParams().put(SysOperLogListDto.Fields.filterParentOperId, source.getFilterParentOperId());
        result.getParams().put(SysOperLogListDto.Fields.filterPreviousOperId, source.getFilterPreviousOperId());
        result.getParams().put(SysOperLogListDto.Fields.filterServiceName, source.getFilterServiceName());
        result.getParams().put(SysOperLogListDto.Fields.filterRequestHeaders, source.getFilterRequestHeaders());
        result.getParams().put(SysOperLogListDto.Fields.filterRequestBody, source.getFilterRequestBody());
        result.getParams().put(SysOperLogListDto.Fields.filterResponseHeaders, source.getFilterResponseHeaders());
        result.getParams().put(SysOperLogListDto.Fields.filterHttpStatus, source.getFilterHttpStatus());
        result.getParams().put(SysOperLogListDto.Fields.filterBusinessCode, source.getFilterBusinessCode());
        result.getParams().put(SysOperLogListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysOperLogListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysOperLogListDto.Fields.filterOperId, source.getFilterOperId());
        result.getParams().put(SysOperLogListDto.Fields.beginOperTime, source.getBeginOperTime());
        result.getParams().put(SysOperLogListDto.Fields.endOperTime, source.getEndOperTime());
        result.getParams().put(SysOperLogListDto.Fields.filterCostTime, source.getFilterCostTime());
        result.getParams().put(SysOperLogListDto.Fields.filterMethod, source.getFilterMethod());
        result.getParams().put(SysOperLogListDto.Fields.filterRequestMethod, source.getFilterRequestMethod());
        result.getParams().put(SysOperLogListDto.Fields.filterOperatorType, source.getFilterOperatorType());
        result.getParams().put(SysOperLogListDto.Fields.filterDeptName, source.getFilterDeptName());
        result.getParams().put(SysOperLogListDto.Fields.filterOperUrl, source.getFilterOperUrl());
        result.getParams().put(SysOperLogListDto.Fields.filterOperLocation, source.getFilterOperLocation());
        result.getParams().put(SysOperLogListDto.Fields.filterOperParam, source.getFilterOperParam());
        result.getParams().put(SysOperLogListDto.Fields.filterJsonResult, source.getFilterJsonResult());
        result.getParams().put(SysOperLogListDto.Fields.filterErrorMsg, source.getFilterErrorMsg());
        return result;
    }

    public SysOperLog sysOperLogExportDtoToSysOperLog(SysOperLogExportDto source) {
        SysOperLog result = new SysOperLog();
        result.setTraceId(source.getTraceId());
        result.setLogSource(source.getLogSource());
        result.setClearable(source.getClearable());
        result.setChangeEventId(source.getChangeEventId());
        result.setOperIp(source.getOperIp());
        result.setTitle(source.getTitle());
        result.setOperName(source.getOperName());
        result.setBusinessType(source.getBusinessType());
        result.setBusinessTypes(source.getBusinessTypes());
        result.setStatus(source.getStatus());
        result.getParams().put(SysOperLogExportDto.Fields.filterParentOperId, source.getFilterParentOperId());
        result.getParams().put(SysOperLogExportDto.Fields.filterPreviousOperId, source.getFilterPreviousOperId());
        result.getParams().put(SysOperLogExportDto.Fields.filterServiceName, source.getFilterServiceName());
        result.getParams().put(SysOperLogExportDto.Fields.filterRequestHeaders, source.getFilterRequestHeaders());
        result.getParams().put(SysOperLogExportDto.Fields.filterRequestBody, source.getFilterRequestBody());
        result.getParams().put(SysOperLogExportDto.Fields.filterResponseHeaders, source.getFilterResponseHeaders());
        result.getParams().put(SysOperLogExportDto.Fields.filterHttpStatus, source.getFilterHttpStatus());
        result.getParams().put(SysOperLogExportDto.Fields.filterBusinessCode, source.getFilterBusinessCode());
        result.getParams().put(SysOperLogExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysOperLogExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysOperLogExportDto.Fields.filterOperId, source.getFilterOperId());
        result.getParams().put(SysOperLogExportDto.Fields.beginOperTime, source.getBeginOperTime());
        result.getParams().put(SysOperLogExportDto.Fields.endOperTime, source.getEndOperTime());
        result.getParams().put(SysOperLogExportDto.Fields.filterCostTime, source.getFilterCostTime());
        result.getParams().put(SysOperLogExportDto.Fields.filterMethod, source.getFilterMethod());
        result.getParams().put(SysOperLogExportDto.Fields.filterRequestMethod, source.getFilterRequestMethod());
        result.getParams().put(SysOperLogExportDto.Fields.filterOperatorType, source.getFilterOperatorType());
        result.getParams().put(SysOperLogExportDto.Fields.filterDeptName, source.getFilterDeptName());
        result.getParams().put(SysOperLogExportDto.Fields.filterOperUrl, source.getFilterOperUrl());
        result.getParams().put(SysOperLogExportDto.Fields.filterOperLocation, source.getFilterOperLocation());
        result.getParams().put(SysOperLogExportDto.Fields.filterOperParam, source.getFilterOperParam());
        result.getParams().put(SysOperLogExportDto.Fields.filterJsonResult, source.getFilterJsonResult());
        result.getParams().put(SysOperLogExportDto.Fields.filterErrorMsg, source.getFilterErrorMsg());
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
