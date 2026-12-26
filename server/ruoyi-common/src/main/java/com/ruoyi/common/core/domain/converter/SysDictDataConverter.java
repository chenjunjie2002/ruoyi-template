package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysDictDataCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictDataEditDto;
import com.ruoyi.common.core.domain.dto.SysDictDataExportDto;
import com.ruoyi.common.core.domain.dto.SysDictDataListDto;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.pojo.SysDictDataExportPojo;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDictDataDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictDataListVo;
import com.ruoyi.common.core.domain.vo.SysDictDataOptionVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictDataConverter {

    public SysDictDataQueryPojo sysDictDataListDtoToSysDictDataQueryPojo(SysDictDataListDto source) {
        SysDictDataQueryPojo result = new SysDictDataQueryPojo();
        result.setDictType(source.getDictType());
        result.setDictLabel(source.getDictLabel());
        result.setStatus(source.getStatus());
        result.setFilterDictCode(source.getFilterDictCode());
        result.setFilterDictValue(source.getFilterDictValue());
        result.setFilterDictSort(source.getFilterDictSort());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCssClass(source.getFilterCssClass());
        result.setFilterListClass(source.getFilterListClass());
        result.setFilterIsDefault(source.getFilterIsDefault());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        return result;
    }

    public SysDictDataQueryPojo sysDictDataExportDtoToSysDictDataQueryPojo(SysDictDataExportDto source) {
        SysDictDataQueryPojo result = new SysDictDataQueryPojo();
        result.setDictType(source.getDictType());
        result.setDictLabel(source.getDictLabel());
        result.setStatus(source.getStatus());
        result.setFilterDictCode(source.getFilterDictCode());
        result.setFilterDictValue(source.getFilterDictValue());
        result.setFilterDictSort(source.getFilterDictSort());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCssClass(source.getFilterCssClass());
        result.setFilterListClass(source.getFilterListClass());
        result.setFilterIsDefault(source.getFilterIsDefault());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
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
        result.setId(source.getDictCode());
        result.setDictSort(source.getDictSort());
        result.setDictLabel(source.getDictLabel());
        result.setDictValue(source.getDictValue());
        result.setDictType(source.getDictType());
        result.setCssClass(source.getCssClass());
        result.setListClass(source.getListClass());
        result.setIsDefault(source.getIsDefault());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictDataListVo sysDictDataToSysDictDataListVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataListVo result = new SysDictDataListVo();
        result.setDictCode(source.getId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictDataDetailVo sysDictDataToSysDictDataDetailVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataDetailVo result = new SysDictDataDetailVo();
        result.setDictCode(source.getId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictDataOptionVo sysDictDataToSysDictDataOptionVo(SysDictData source) {
        if (source == null) {
            return null;
        }
        SysDictDataOptionVo result = new SysDictDataOptionVo();
        result.setDictCode(source.getId());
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

    public SysDictDataExportPojo sysDictDataToSysDictDataExportPojo(SysDictData source) {
        SysDictDataExportPojo row = new SysDictDataExportPojo();
        row.setDictCode(source.getId());
        row.setDictSort(source.getDictSort());
        row.setDictLabel(source.getDictLabel());
        row.setDictValue(source.getDictValue());
        row.setDictType(source.getDictType());
        row.setIsDefault(ChangeLogConstants.label(SysDictData.Fields.isDefault, source.getIsDefault()));
        row.setStatus(ChangeLogConstants.label(SysDictData.Fields.status, source.getStatus()));
        return row;
    }
}
