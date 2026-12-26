package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysDictTypeCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeEditDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeExportDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeListDto;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictTypeExportPojo;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDictTypeDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeListVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeOptionVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictTypeConverter {

    public SysDictTypeQueryPojo sysDictTypeListDtoToSysDictTypeQueryPojo(SysDictTypeListDto source) {
        SysDictTypeQueryPojo result = new SysDictTypeQueryPojo();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterDictId(source.getFilterDictId());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        return result;
    }

    public SysDictTypeQueryPojo sysDictTypeExportDtoToSysDictTypeQueryPojo(SysDictTypeExportDto source) {
        SysDictTypeQueryPojo result = new SysDictTypeQueryPojo();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterDictId(source.getFilterDictId());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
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
        result.setId(source.getDictId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictTypeListVo sysDictTypeToSysDictTypeListVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeListVo result = new SysDictTypeListVo();
        result.setDictId(source.getId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictTypeDetailVo sysDictTypeToSysDictTypeDetailVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeDetailVo result = new SysDictTypeDetailVo();
        result.setDictId(source.getId());
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDictTypeOptionVo sysDictTypeToSysDictTypeOptionVo(SysDictType source) {
        if (source == null) {
            return null;
        }
        SysDictTypeOptionVo result = new SysDictTypeOptionVo();
        result.setDictId(source.getId());
        result.setDictType(source.getDictType());
        result.setDictName(source.getDictName());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysDictTypeExportPojo sysDictTypeToSysDictTypeExportPojo(SysDictType source) {
        SysDictTypeExportPojo row = new SysDictTypeExportPojo();
        row.setDictId(source.getId());
        row.setDictName(source.getDictName());
        row.setDictType(source.getDictType());
        row.setStatus(ChangeLogConstants.label(SysDictType.Fields.status, source.getStatus()));
        return row;
    }
}
