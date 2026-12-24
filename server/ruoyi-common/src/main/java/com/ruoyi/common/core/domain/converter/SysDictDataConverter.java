package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysDictDataCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictDataEditDto;
import com.ruoyi.common.core.domain.dto.SysDictDataExportDto;
import com.ruoyi.common.core.domain.dto.SysDictDataListDto;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.vo.SysDictDataDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictDataListVo;
import com.ruoyi.common.core.domain.vo.SysDictDataOptionVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictDataConverter {

    public SysDictData sysDictDataListDtoToSysDictData(SysDictDataListDto source) {
        SysDictData result = new SysDictData();
        result.setDictType(source.getDictType());
        result.setDictLabel(source.getDictLabel());
        result.setStatus(source.getStatus());
        result.getParams().put(SysDictDataListDto.Fields.filterDictCode, source.getFilterDictCode());
        result.getParams().put(SysDictDataListDto.Fields.filterDictValue, source.getFilterDictValue());
        result.getParams().put(SysDictDataListDto.Fields.filterDictSort, source.getFilterDictSort());
        result.getParams().put(SysDictDataListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysDictDataListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysDictDataListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysDictDataListDto.Fields.filterCssClass, source.getFilterCssClass());
        result.getParams().put(SysDictDataListDto.Fields.filterListClass, source.getFilterListClass());
        result.getParams().put(SysDictDataListDto.Fields.filterIsDefault, source.getFilterIsDefault());
        result.getParams().put(SysDictDataListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysDictDataListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysDictDataListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysDictDataListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDictData sysDictDataExportDtoToSysDictData(SysDictDataExportDto source) {
        SysDictData result = new SysDictData();
        result.setDictType(source.getDictType());
        result.setDictLabel(source.getDictLabel());
        result.setStatus(source.getStatus());
        result.getParams().put(SysDictDataExportDto.Fields.filterDictCode, source.getFilterDictCode());
        result.getParams().put(SysDictDataExportDto.Fields.filterDictValue, source.getFilterDictValue());
        result.getParams().put(SysDictDataExportDto.Fields.filterDictSort, source.getFilterDictSort());
        result.getParams().put(SysDictDataExportDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysDictDataExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysDictDataExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysDictDataExportDto.Fields.filterCssClass, source.getFilterCssClass());
        result.getParams().put(SysDictDataExportDto.Fields.filterListClass, source.getFilterListClass());
        result.getParams().put(SysDictDataExportDto.Fields.filterIsDefault, source.getFilterIsDefault());
        result.getParams().put(SysDictDataExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysDictDataExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysDictDataExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysDictDataExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDictData sysDictDataCreateDtoToSysDictData(SysDictDataCreateDto source) {
        SysDictData result = new SysDictData();
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictData sysDictDataEditDtoToSysDictData(SysDictDataEditDto source) {
        SysDictData result = new SysDictData();
        result.setDictCode(source.getDictCode());
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictDataListVo sysDictDataToSysDictDataListVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataListVo result = new SysDictDataListVo();
        result.setDictCode(source.getDictCode());
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictDataDetailVo sysDictDataToSysDictDataDetailVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataDetailVo result = new SysDictDataDetailVo();
        result.setDictCode(source.getDictCode());
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysDictDataOptionVo sysDictDataToSysDictDataOptionVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataOptionVo result = new SysDictDataOptionVo();
        result.setDictCode(source.getDictCode());
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }
}
