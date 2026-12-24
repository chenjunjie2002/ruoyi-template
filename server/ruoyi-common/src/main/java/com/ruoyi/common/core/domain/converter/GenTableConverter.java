package com.ruoyi.common.core.domain.converter;

import cn.hutool.core.convert.Convert;
import com.ruoyi.common.core.domain.dto.GenDatabaseTableListDto;
import com.ruoyi.common.core.domain.dto.GenTableEditDto;
import com.ruoyi.common.core.domain.dto.GenTableListDto;
import com.ruoyi.common.core.domain.entity.GenTable;
import com.ruoyi.common.core.domain.vo.GenDatabaseTableListVo;
import com.ruoyi.common.core.domain.vo.GenTableDetailVo;
import com.ruoyi.common.core.domain.vo.GenTableListVo;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class GenTableConverter {

    public GenTable genTableListDtoToGenTable(GenTableListDto source) {
        GenTable result = new GenTable();
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.getParams().put(GenTableListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(GenTableListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(GenTableListDto.Fields.filterTableId, source.getFilterTableId());
        result.getParams().put(GenTableListDto.Fields.filterClassName, source.getFilterClassName());
        result.getParams().put(GenTableListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(GenTableListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(GenTableListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(GenTableListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(GenTableListDto.Fields.filterSubTableName, source.getFilterSubTableName());
        result.getParams().put(GenTableListDto.Fields.filterSubTableFkName, source.getFilterSubTableFkName());
        result.getParams().put(GenTableListDto.Fields.filterTplCategory, source.getFilterTplCategory());
        result.getParams().put(GenTableListDto.Fields.filterTplWebType, source.getFilterTplWebType());
        result.getParams().put(GenTableListDto.Fields.filterPackageName, source.getFilterPackageName());
        result.getParams().put(GenTableListDto.Fields.filterModuleName, source.getFilterModuleName());
        result.getParams().put(GenTableListDto.Fields.filterBusinessName, source.getFilterBusinessName());
        result.getParams().put(GenTableListDto.Fields.filterFunctionName, source.getFilterFunctionName());
        result.getParams().put(GenTableListDto.Fields.filterFunctionAuthor, source.getFilterFunctionAuthor());
        result.getParams().put(GenTableListDto.Fields.filterFormColNum, source.getFilterFormColNum());
        result.getParams().put(GenTableListDto.Fields.filterGenType, source.getFilterGenType());
        result.getParams().put(GenTableListDto.Fields.filterGenPath, source.getFilterGenPath());
        result.getParams().put(GenTableListDto.Fields.filterOptions, source.getFilterOptions());
        result.getParams().put(GenTableListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(GenTableListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(GenTableListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public GenTable genDatabaseTableListDtoToGenTable(GenDatabaseTableListDto source) {
        GenTable result = new GenTable();
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.getParams().put(GenDatabaseTableListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(GenDatabaseTableListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(GenDatabaseTableListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(GenDatabaseTableListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(GenDatabaseTableListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(GenDatabaseTableListDto.Fields.endTime, source.getEndTime());
        return result;
    }

    public GenTableListVo genTableToGenTableListVo(GenTable source) {
        if (source == null) {
            return null;
        }
        GenTableListVo result = new GenTableListVo();
        result.setTableId(source.getTableId());
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.setSubTableName(source.getSubTableName());
        result.setSubTableFkName(source.getSubTableFkName());
        result.setClassName(source.getClassName());
        result.setTplCategory(source.getTplCategory());
        result.setTplWebType(source.getTplWebType());
        result.setPackageName(source.getPackageName());
        result.setModuleName(source.getModuleName());
        result.setBusinessName(source.getBusinessName());
        result.setFunctionName(source.getFunctionName());
        result.setFunctionAuthor(source.getFunctionAuthor());
        result.setFormColNum(source.getFormColNum());
        result.setGenType(source.getGenType());
        result.setGenPath(source.getGenPath());
        result.setOptions(source.getOptions());
        result.setTreeCode(source.getTreeCode());
        result.setTreeParentCode(source.getTreeParentCode());
        result.setTreeName(source.getTreeName());
        result.setParentMenuId(Convert.toStr(source.getParentMenuId(), null));
        result.setParentMenuName(source.getParentMenuName());
        result.setView(source.isView());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public GenDatabaseTableListVo genTableToGenDatabaseTableListVo(GenTable source) {
        if (source == null) {
            return null;
        }
        GenDatabaseTableListVo result = new GenDatabaseTableListVo();
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateTime(source.getUpdateTime());
        return result;
    }

    public GenTableDetailVo.TableVo genTableToGenTableDetailVoTableVo(GenTable source) {
        if (source == null) {
            return null;
        }
        GenTableDetailVo.TableVo result = new GenTableDetailVo.TableVo();
        result.setTableId(source.getTableId());
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.setSubTableName(source.getSubTableName());
        result.setSubTableFkName(source.getSubTableFkName());
        result.setClassName(source.getClassName());
        result.setTplCategory(source.getTplCategory());
        result.setTplWebType(source.getTplWebType());
        result.setPackageName(source.getPackageName());
        result.setModuleName(source.getModuleName());
        result.setBusinessName(source.getBusinessName());
        result.setFunctionName(source.getFunctionName());
        result.setFunctionAuthor(source.getFunctionAuthor());
        result.setFormColNum(source.getFormColNum());
        result.setGenType(source.getGenType());
        result.setGenPath(source.getGenPath());
        result.setOptions(source.getOptions());
        result.setTreeCode(source.getTreeCode());
        result.setTreeParentCode(source.getTreeParentCode());
        result.setTreeName(source.getTreeName());
        result.setParentMenuId(Convert.toStr(source.getParentMenuId(), null));
        result.setParentMenuName(source.getParentMenuName());
        result.setView(source.isView());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setColumns(source.getColumns() == null ? List.of() : source.getColumns().stream()
                .map(GenTableColumnConverter::genTableColumnToGenTableDetailVoColumnVo).toList());
        return result;
    }

    public GenTable genTableEditDtoToGenTable(GenTableEditDto source) {
        GenTable result = new GenTable();
        result.setTableId(source.getTableId());
        result.setTableName(source.getTableName());
        result.setTableComment(source.getTableComment());
        result.setSubTableName(source.getSubTableName());
        result.setSubTableFkName(source.getSubTableFkName());
        result.setClassName(source.getClassName());
        result.setTplCategory(source.getTplCategory());
        result.setTplWebType(source.getTplWebType());
        result.setPackageName(source.getPackageName());
        result.setModuleName(source.getModuleName());
        result.setBusinessName(source.getBusinessName());
        result.setFunctionName(source.getFunctionName());
        result.setFunctionAuthor(source.getFunctionAuthor());
        result.setFormColNum(source.getFormColNum());
        result.setGenType(source.getGenType());
        result.setGenPath(source.getGenPath());
        result.setRemark(source.getRemark());
        result.getParams().put(GenTableEditDto.Fields.treeCode, source.getTreeCode());
        result.getParams().put(GenTableEditDto.Fields.treeParentCode, source.getTreeParentCode());
        result.getParams().put(GenTableEditDto.Fields.treeName, source.getTreeName());
        result.getParams().put(GenTableEditDto.Fields.parentMenuId, source.getParentMenuId());
        result.getParams().put(GenTableEditDto.Fields.genView, source.getGenView());
        result.setColumns(source.getColumns().stream()
                .map(GenTableColumnConverter::genTableEditDtoColumnDtoToGenTableColumn).toList());
        return result;
    }
}
