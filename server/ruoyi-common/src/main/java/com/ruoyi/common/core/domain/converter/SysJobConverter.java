package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysJobCreateDto;
import com.ruoyi.common.core.domain.dto.SysJobEditDto;
import com.ruoyi.common.core.domain.dto.SysJobExportDto;
import com.ruoyi.common.core.domain.dto.SysJobListDto;
import com.ruoyi.common.core.domain.dto.SysJobRunDto;
import com.ruoyi.common.core.domain.dto.SysJobStatusDto;
import com.ruoyi.common.core.domain.entity.SysJob;
import com.ruoyi.common.core.domain.vo.SysJobDetailVo;
import com.ruoyi.common.core.domain.vo.SysJobListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysJobConverter {

    public SysJob sysJobListDtoToSysJob(SysJobListDto source) {
        SysJob result = new SysJob();
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setStatus(source.getStatus());
        result.setInvokeTarget(source.getInvokeTarget());
        result.getParams().put(SysJobListDto.Fields.filterJobId, source.getFilterJobId());
        result.getParams().put(SysJobListDto.Fields.filterCronExpression, source.getFilterCronExpression());
        result.getParams().put(SysJobListDto.Fields.filterMisfirePolicy, source.getFilterMisfirePolicy());
        result.getParams().put(SysJobListDto.Fields.filterConcurrent, source.getFilterConcurrent());
        result.getParams().put(SysJobListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysJobListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysJobListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysJobListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysJobListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysJobListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysJobListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysJob sysJobExportDtoToSysJob(SysJobExportDto source) {
        SysJob result = new SysJob();
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setStatus(source.getStatus());
        result.setInvokeTarget(source.getInvokeTarget());
        result.getParams().put(SysJobExportDto.Fields.filterJobId, source.getFilterJobId());
        result.getParams().put(SysJobExportDto.Fields.filterCronExpression, source.getFilterCronExpression());
        result.getParams().put(SysJobExportDto.Fields.filterMisfirePolicy, source.getFilterMisfirePolicy());
        result.getParams().put(SysJobExportDto.Fields.filterConcurrent, source.getFilterConcurrent());
        result.getParams().put(SysJobExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysJobExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysJobExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysJobExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysJobExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysJobExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysJobExportDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysJob sysJobCreateDtoToSysJob(SysJobCreateDto source) {
        SysJob result = new SysJob();
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setCronExpression(source.getCronExpression());
        result.setMisfirePolicy(source.getMisfirePolicy());
        result.setConcurrent(source.getConcurrent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysJob sysJobEditDtoToSysJob(SysJobEditDto source) {
        SysJob result = new SysJob();
        result.setJobId(source.getJobId());
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setCronExpression(source.getCronExpression());
        result.setMisfirePolicy(source.getMisfirePolicy());
        result.setConcurrent(source.getConcurrent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysJob sysJobStatusDtoToSysJob(SysJobStatusDto source) {
        SysJob result = new SysJob();
        result.setJobId(source.getJobId());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysJob sysJobRunDtoToSysJob(SysJobRunDto source) {
        SysJob result = new SysJob();
        result.setJobId(source.getJobId());
        result.setJobGroup(source.getJobGroup());
        return result;
    }

    public SysJobListVo sysJobToSysJobListVo(SysJob source) {
        if (source == null) {
            return null;
        }
        SysJobListVo result = new SysJobListVo();
        result.setJobId(source.getJobId());
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setCronExpression(source.getCronExpression());
        result.setMisfirePolicy(source.getMisfirePolicy());
        result.setConcurrent(source.getConcurrent());
        result.setStatus(source.getStatus());
        result.setNextValidTime(source.getNextValidTime());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysJobDetailVo sysJobToSysJobDetailVo(SysJob source) {
        if (source == null) {
            return null;
        }
        SysJobDetailVo result = new SysJobDetailVo();
        result.setJobId(source.getJobId());
        result.setJobName(source.getJobName());
        result.setJobGroup(source.getJobGroup());
        result.setInvokeTarget(source.getInvokeTarget());
        result.setCronExpression(source.getCronExpression());
        result.setMisfirePolicy(source.getMisfirePolicy());
        result.setConcurrent(source.getConcurrent());
        result.setStatus(source.getStatus());
        result.setNextValidTime(source.getNextValidTime());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }
}
