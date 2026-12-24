package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysJobLogExportDto;
import com.ruoyi.common.core.domain.dto.SysJobLogListDto;
import com.ruoyi.common.core.domain.entity.SysJobLog;
import com.ruoyi.common.core.domain.vo.SysJobLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysJobLogListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysJobLogConverter {

    public SysJobLog sysJobLogListDtoToSysJobLog(SysJobLogListDto source) {
        SysJobLog result = new SysJobLog();
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setStatus(source.getStatus());
        result.setInvokeTarget(source.getInvokeTarget());
        result.getParams().put(SysJobLogListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysJobLogListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysJobLogListDto.Fields.filterJobLogId, source.getFilterJobLogId());
        result.getParams().put(SysJobLogListDto.Fields.filterJobMessage, source.getFilterJobMessage());
        result.getParams().put(SysJobLogListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysJobLogListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysJobLogListDto.Fields.beginStartTime, source.getBeginStartTime());
        result.getParams().put(SysJobLogListDto.Fields.endStartTime, source.getEndStartTime());
        result.getParams().put(SysJobLogListDto.Fields.beginEndTime, source.getBeginEndTime());
        result.getParams().put(SysJobLogListDto.Fields.endEndTime, source.getEndEndTime());
        result.getParams().put(SysJobLogListDto.Fields.filterExceptionInfo, source.getFilterExceptionInfo());
        return result;
    }

    public SysJobLog sysJobLogExportDtoToSysJobLog(SysJobLogExportDto source) {
        SysJobLog result = new SysJobLog();
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setStatus(source.getStatus());
        result.setInvokeTarget(source.getInvokeTarget());
        result.getParams().put(SysJobLogExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysJobLogExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysJobLogExportDto.Fields.filterJobLogId, source.getFilterJobLogId());
        result.getParams().put(SysJobLogExportDto.Fields.filterJobMessage, source.getFilterJobMessage());
        result.getParams().put(SysJobLogExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysJobLogExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysJobLogExportDto.Fields.beginStartTime, source.getBeginStartTime());
        result.getParams().put(SysJobLogExportDto.Fields.endStartTime, source.getEndStartTime());
        result.getParams().put(SysJobLogExportDto.Fields.beginEndTime, source.getBeginEndTime());
        result.getParams().put(SysJobLogExportDto.Fields.endEndTime, source.getEndEndTime());
        result.getParams().put(SysJobLogExportDto.Fields.filterExceptionInfo, source.getFilterExceptionInfo());
        return result;
    }

    public SysJobLogListVo sysJobLogToSysJobLogListVo(SysJobLog source) {
        if (source == null) {
            return null;
        }
        SysJobLogListVo result = new SysJobLogListVo();
        result.setJobLogId(source.getJobLogId());
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setJobMessage(source.getJobMessage());
        result.setStatus(source.getStatus());
        result.setExceptionInfo(source.getExceptionInfo());
        result.setStartTime(source.getStartTime());
        result.setEndTime(source.getEndTime());
        result.setCreateTime(source.getCreateTime());
        return result;
    }

    public SysJobLogDetailVo sysJobLogToSysJobLogDetailVo(SysJobLog source) {
        if (source == null) {
            return null;
        }
        SysJobLogDetailVo result = new SysJobLogDetailVo();
        result.setJobLogId(source.getJobLogId());
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setJobMessage(source.getJobMessage());
        result.setStatus(source.getStatus());
        result.setExceptionInfo(source.getExceptionInfo());
        result.setStartTime(source.getStartTime());
        result.setEndTime(source.getEndTime());
        result.setCreateTime(source.getCreateTime());
        return result;
    }
}
