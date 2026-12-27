package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.dto.SysOperLogListDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogExportPojo;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import com.ruoyi.common.core.domain.vo.SysOperLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysOperLogListVo;
import com.ruoyi.common.core.domain.vo.SysOperLogTraceVo;
import com.ruoyi.common.enums.BusinessStatus;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.OperatorType;
import com.ruoyi.common.interf.IEnums;
import lombok.experimental.UtilityClass;

/** 转换操作日志筛选条件、列表摘要、完整报文及调用链节点。 */
@UtilityClass
public class SysOperLogConverter {

    /**
     * 提取操作日志列表请求中的筛选条件。
     *
     * @param source 操作日志列表请求
     * @return 供操作日志查询使用的条件对象
     */
    public SysOperLogQueryPojo sysOperLogListDtoToSysOperLogQueryPojo(SysOperLogListDto source) {
        SysOperLogQueryPojo result = new SysOperLogQueryPojo();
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
        result.setFilterParentOperId(source.getFilterParentOperId());
        result.setFilterPreviousOperId(source.getFilterPreviousOperId());
        result.setFilterServiceName(source.getFilterServiceName());
        result.setFilterRequestHeaders(source.getFilterRequestHeaders());
        result.setFilterRequestBody(source.getFilterRequestBody());
        result.setFilterResponseHeaders(source.getFilterResponseHeaders());
        result.setFilterHttpStatus(source.getFilterHttpStatus());
        result.setFilterBusinessCode(source.getFilterBusinessCode());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterOperId(source.getFilterOperId());
        result.setBeginOperTime(source.getBeginOperTime());
        result.setEndOperTime(source.getEndOperTime());
        result.setFilterCostTime(source.getFilterCostTime());
        result.setFilterMethod(source.getFilterMethod());
        result.setFilterRequestMethod(source.getFilterRequestMethod());
        result.setFilterOperatorType(source.getFilterOperatorType());
        result.setFilterDeptName(source.getFilterDeptName());
        result.setFilterOperUrl(source.getFilterOperUrl());
        result.setFilterOperLocation(source.getFilterOperLocation());
        result.setFilterOperParam(source.getFilterOperParam());
        result.setFilterJsonResult(source.getFilterJsonResult());
        result.setFilterErrorMsg(source.getFilterErrorMsg());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    /**
     * 提取操作日志导出请求中的筛选条件。
     *
     * @param source 操作日志导出请求
     * @return 供操作日志查询使用的条件对象
     */
    public SysOperLogQueryPojo sysOperLogExportDtoToSysOperLogQueryPojo(SysOperLogExportDto source) {
        SysOperLogQueryPojo result = new SysOperLogQueryPojo();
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
        result.setFilterParentOperId(source.getFilterParentOperId());
        result.setFilterPreviousOperId(source.getFilterPreviousOperId());
        result.setFilterServiceName(source.getFilterServiceName());
        result.setFilterRequestHeaders(source.getFilterRequestHeaders());
        result.setFilterRequestBody(source.getFilterRequestBody());
        result.setFilterResponseHeaders(source.getFilterResponseHeaders());
        result.setFilterHttpStatus(source.getFilterHttpStatus());
        result.setFilterBusinessCode(source.getFilterBusinessCode());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterOperId(source.getFilterOperId());
        result.setBeginOperTime(source.getBeginOperTime());
        result.setEndOperTime(source.getEndOperTime());
        result.setFilterCostTime(source.getFilterCostTime());
        result.setFilterMethod(source.getFilterMethod());
        result.setFilterRequestMethod(source.getFilterRequestMethod());
        result.setFilterOperatorType(source.getFilterOperatorType());
        result.setFilterDeptName(source.getFilterDeptName());
        result.setFilterOperUrl(source.getFilterOperUrl());
        result.setFilterOperLocation(source.getFilterOperLocation());
        result.setFilterOperParam(source.getFilterOperParam());
        result.setFilterJsonResult(source.getFilterJsonResult());
        result.setFilterErrorMsg(source.getFilterErrorMsg());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    /**
     * 提取操作日志列表摘要，省略请求体、响应体和异常详情。
     *
     * @param sysOperLog 操作日志
     * @return 操作日志列表项
     */
    public SysOperLogListVo sysOperLogToSysOperLogListVo(SysOperLog sysOperLog) {
        SysOperLogListVo result = new SysOperLogListVo();
        result.setOperId(sysOperLog.getId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentSysOperLogId());
        result.setPreviousOperId(sysOperLog.getPreviousSysOperLogId());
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

    /**
     * 组装单条操作日志的调用信息、请求响应报文和异常详情。
     *
     * @param sysOperLog 完整操作日志
     * @return 操作日志详情
     */
    public SysOperLogDetailVo sysOperLogToSysOperLogDetailVo(SysOperLog sysOperLog) {
        SysOperLogDetailVo result = new SysOperLogDetailVo();
        result.setOperId(sysOperLog.getId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentSysOperLogId());
        result.setPreviousOperId(sysOperLog.getPreviousSysOperLogId());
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

    /**
     * 提取调用链展示所需的节点、父子关系和前序关系。
     *
     * @param sysOperLog 操作日志
     * @return 带状态和耗时的调用节点
     */
    public SysOperLogTraceVo sysOperLogToSysOperLogTraceVo(SysOperLog sysOperLog) {
        SysOperLogTraceVo result = new SysOperLogTraceVo();
        result.setOperId(sysOperLog.getId());
        result.setTraceId(sysOperLog.getTraceId());
        result.setParentOperId(sysOperLog.getParentSysOperLogId());
        result.setPreviousOperId(sysOperLog.getPreviousSysOperLogId());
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

    /**
     * 将操作类型、人员类别和状态转换为展示文本，为耗时补充毫秒单位。
     *
     * @param source 操作日志
     * @return Excel 汇总表的一行数据
     */
    public SysOperLogExportPojo sysOperLogToSysOperLogExportPojo(SysOperLog source) {
        SysOperLogExportPojo row = new SysOperLogExportPojo();
        row.setOperId(source.getId());
        row.setChangeEventId(source.getChangeEventId());
        row.setTraceId(source.getTraceId());
        row.setParentOperId(source.getParentSysOperLogId());
        row.setPreviousOperId(source.getPreviousSysOperLogId());
        row.setLogSource(switch (source.getLogSource()) {
            case OperLogConstants.CONTROLLER -> "Controller";
            case OperLogConstants.FEIGN -> "Feign";
            case OperLogConstants.XXL_JOB -> "定时任务";
            case null, default -> source.getLogSource();
        });
        row.setServiceName(source.getServiceName());
        row.setHttpStatus(source.getHttpStatus());
        row.setBusinessCode(source.getBusinessCode());
        row.setClearable(Boolean.TRUE.equals(source.getClearable()) ? "可清除" : "不可清除");
        row.setTitle(source.getTitle());
        row.setBusinessType(label(BusinessType.values(), source.getBusinessType()));
        row.setMethod(source.getMethod());
        row.setRequestMethod(source.getRequestMethod());
        row.setOperatorType(label(OperatorType.values(), source.getOperatorType()));
        row.setOperName(source.getOperName());
        row.setDeptName(source.getDeptName());
        row.setOperIp(source.getOperIp());
        row.setOperLocation(source.getOperLocation());
        row.setStatus(BusinessStatus.SUCCESS.getValue().equals(source.getStatus()) ? "正常" : "异常");
        row.setOperTime(source.getOperTime());
        row.setCostTime(source.getCostTime() == null ? null : source.getCostTime() + "毫秒");
        return row;
    }

    /**
     * 按数值查找枚举的展示文本。
     *
     * @param types 可选的枚举项
     * @param value 待转换的业务编码
     * @return 匹配的名称，未知编码保留数值文本，空编码返回 null
     */
    private String label(IEnums<String, Integer>[] types, Integer value) {
        for (IEnums<String, Integer> type : types) {
            if (type.getValue().equals(value)) {
                return type.getLabel();
            }
        }
        return value == null ? null : value.toString();
    }
}
