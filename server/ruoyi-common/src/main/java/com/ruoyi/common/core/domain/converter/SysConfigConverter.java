package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysConfigCreateDto;
import com.ruoyi.common.core.domain.dto.SysConfigEditDto;
import com.ruoyi.common.core.domain.dto.SysConfigExportDto;
import com.ruoyi.common.core.domain.dto.SysConfigListDto;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.vo.SysConfigDetailVo;
import com.ruoyi.common.core.domain.vo.SysConfigListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysConfigConverter {

    public SysConfig sysConfigListDtoToSysConfig(SysConfigListDto source) {
        SysConfig result = new SysConfig();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigType(source.getConfigType());
        result.getParams().put(SysConfigListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysConfigListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysConfigListDto.Fields.filterConfigId, source.getFilterConfigId());
        result.getParams().put(SysConfigListDto.Fields.filterConfigValue, source.getFilterConfigValue());
        result.getParams().put(SysConfigListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysConfigListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysConfigListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysConfigListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysConfigListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysConfigListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysConfigListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysConfig sysConfigExportDtoToSysConfig(SysConfigExportDto source) {
        SysConfig result = new SysConfig();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigType(source.getConfigType());
        result.getParams().put(SysConfigExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysConfigExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysConfigExportDto.Fields.filterConfigId, source.getFilterConfigId());
        result.getParams().put(SysConfigExportDto.Fields.filterConfigValue, source.getFilterConfigValue());
        result.getParams().put(SysConfigExportDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysConfigExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysConfigExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysConfigExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysConfigExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysConfigExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysConfigExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysConfig sysConfigCreateDtoToSysConfig(SysConfigCreateDto source) {
        SysConfig result = new SysConfig();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysConfig sysConfigEditDtoToSysConfig(SysConfigEditDto source) {
        SysConfig result = new SysConfig();
        result.setConfigId(source.getConfigId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysConfigListVo sysConfigToSysConfigListVo(SysConfig source) {
        if (source == null) {
            return null;
        }
        SysConfigListVo result = new SysConfigListVo();
        result.setConfigId(source.getConfigId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysConfigDetailVo sysConfigToSysConfigDetailVo(SysConfig source) {
        if (source == null) {
            return null;
        }
        SysConfigDetailVo result = new SysConfigDetailVo();
        result.setConfigId(source.getConfigId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }
}
