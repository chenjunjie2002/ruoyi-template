package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysConfigCreateDto;
import com.ruoyi.common.core.domain.dto.SysConfigEditDto;
import com.ruoyi.common.core.domain.dto.SysConfigExportDto;
import com.ruoyi.common.core.domain.dto.SysConfigListDto;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigExportPojo;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import com.ruoyi.common.core.domain.vo.SysConfigDetailVo;
import com.ruoyi.common.core.domain.vo.SysConfigListVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysConfigConverter {

    public SysConfigQueryPojo sysConfigListDtoToSysConfigQueryPojo(SysConfigListDto source) {
        SysConfigQueryPojo result = new SysConfigQueryPojo();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigType(source.getConfigType());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterConfigId(source.getFilterConfigId());
        result.setFilterConfigValue(source.getFilterConfigValue());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        return result;
    }

    public SysConfigQueryPojo sysConfigExportDtoToSysConfigQueryPojo(SysConfigExportDto source) {
        SysConfigQueryPojo result = new SysConfigQueryPojo();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigType(source.getConfigType());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterConfigId(source.getFilterConfigId());
        result.setFilterConfigValue(source.getFilterConfigValue());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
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
        result.setId(source.getConfigId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysConfigListVo sysConfigToSysConfigListVo(SysConfig source) {
        if (source == null) {
            return null;
        }
        SysConfigListVo result = new SysConfigListVo();
        result.setConfigId(source.getId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysConfigDetailVo sysConfigToSysConfigDetailVo(SysConfig source) {
        if (source == null) {
            return null;
        }
        SysConfigDetailVo result = new SysConfigDetailVo();
        result.setConfigId(source.getId());
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysConfigExportPojo sysConfigToSysConfigExportPojo(SysConfig source) {
        SysConfigExportPojo row = new SysConfigExportPojo();
        row.setConfigId(source.getId());
        row.setConfigName(source.getConfigName());
        row.setConfigKey(source.getConfigKey());
        row.setConfigValue(source.getConfigValue());
        row.setConfigType(ChangeLogConstants.label(SysConfig.Fields.configType, source.getConfigType()));
        return row;
    }
}
