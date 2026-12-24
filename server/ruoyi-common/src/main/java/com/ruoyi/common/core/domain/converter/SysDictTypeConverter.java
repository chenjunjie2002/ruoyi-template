package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysDictTypeCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeEditDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeExportDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeListDto;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.vo.SysDictTypeDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeListVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeOptionVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictTypeConverter {

    public SysDictType sysDictTypeListDtoToSysDictType(SysDictTypeListDto source) {
        SysDictType result = new SysDictType();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.getParams().put(SysDictTypeListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysDictTypeListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysDictTypeListDto.Fields.filterDictId, source.getFilterDictId());
        result.getParams().put(SysDictTypeListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysDictTypeListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysDictTypeListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysDictTypeListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysDictTypeListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysDictTypeListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysDictTypeListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDictType sysDictTypeExportDtoToSysDictType(SysDictTypeExportDto source) {
        SysDictType result = new SysDictType();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.getParams().put(SysDictTypeExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysDictTypeExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysDictTypeExportDto.Fields.filterDictId, source.getFilterDictId());
        result.getParams().put(SysDictTypeExportDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysDictTypeExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysDictTypeExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysDictTypeExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysDictTypeExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysDictTypeExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysDictTypeExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDictType sysDictTypeCreateDtoToSysDictType(SysDictTypeCreateDto source) {
        SysDictType result = new SysDictType();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictType sysDictTypeEditDtoToSysDictType(SysDictTypeEditDto source) {
        SysDictType result = new SysDictType();
        result.setDictId(source.getDictId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictTypeListVo sysDictTypeToSysDictTypeListVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeListVo result = new SysDictTypeListVo();
        result.setDictId(source.getDictId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictTypeDetailVo sysDictTypeToSysDictTypeDetailVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeDetailVo result = new SysDictTypeDetailVo();
        result.setDictId(source.getDictId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictTypeOptionVo sysDictTypeToSysDictTypeOptionVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeOptionVo result = new SysDictTypeOptionVo();
        result.setDictId(source.getDictId());
        result.setDictType(source.getDictType());
        result.setDictName(source.getDictName());
        result.setStatus(source.getStatus());
        return result;
    }
}
