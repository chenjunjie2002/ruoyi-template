package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.GenTableEditDto;
import com.ruoyi.common.core.domain.entity.GenTableColumn;
import com.ruoyi.common.core.domain.vo.GenTableColumnListVo;
import com.ruoyi.common.core.domain.vo.GenTableDetailVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class GenTableColumnConverter {

    public GenTableColumnListVo genTableColumnToGenTableColumnListVo(GenTableColumn source) {
        if (source == null) {
            return null;
        }
        GenTableColumnListVo result = new GenTableColumnListVo();
        result.setColumnId(source.getColumnId());
        result.setTableId(source.getTableId());
        result.setColumnName(source.getColumnName());
        result.setColumnComment(source.getColumnComment());
        result.setColumnType(source.getColumnType());
        result.setJavaType(source.getJavaType());
        result.setJavaField(source.getJavaField());
        result.setIsPk(source.getIsPk());
        result.setIsIncrement(source.getIsIncrement());
        result.setIsRequired(source.getIsRequired());
        result.setIsInsert(source.getIsInsert());
        result.setIsEdit(source.getIsEdit());
        result.setIsList(source.getIsList());
        result.setIsQuery(source.getIsQuery());
        result.setQueryType(source.getQueryType());
        result.setHtmlType(source.getHtmlType());
        result.setDictType(source.getDictType());
        result.setSort(source.getSort());
        return result;
    }

    public GenTableDetailVo.ColumnVo genTableColumnToGenTableDetailVoColumnVo(GenTableColumn source) {
        if (source == null) {
            return null;
        }
        GenTableDetailVo.ColumnVo result = new GenTableDetailVo.ColumnVo();
        result.setColumnId(source.getColumnId());
        result.setTableId(source.getTableId());
        result.setColumnName(source.getColumnName());
        result.setColumnComment(source.getColumnComment());
        result.setColumnType(source.getColumnType());
        result.setJavaType(source.getJavaType());
        result.setJavaField(source.getJavaField());
        result.setIsPk(source.getIsPk());
        result.setIsIncrement(source.getIsIncrement());
        result.setIsRequired(source.getIsRequired());
        result.setIsInsert(source.getIsInsert());
        result.setIsEdit(source.getIsEdit());
        result.setIsList(source.getIsList());
        result.setIsQuery(source.getIsQuery());
        result.setQueryType(source.getQueryType());
        result.setHtmlType(source.getHtmlType());
        result.setDictType(source.getDictType());
        result.setSort(source.getSort());
        return result;
    }

    public GenTableColumn genTableEditDtoColumnDtoToGenTableColumn(GenTableEditDto.ColumnDto source) {
        GenTableColumn result = new GenTableColumn();
        result.setColumnId(source.getColumnId());
        result.setTableId(source.getTableId());
        result.setColumnName(source.getColumnName());
        result.setColumnComment(source.getColumnComment());
        result.setColumnType(source.getColumnType());
        result.setJavaType(source.getJavaType());
        result.setJavaField(source.getJavaField());
        result.setIsPk(source.getIsPk());
        result.setIsIncrement(source.getIsIncrement());
        result.setIsRequired(source.getIsRequired());
        result.setIsInsert(source.getIsInsert());
        result.setIsEdit(source.getIsEdit());
        result.setIsList(source.getIsList());
        result.setIsQuery(source.getIsQuery());
        result.setQueryType(source.getQueryType());
        result.setHtmlType(source.getHtmlType());
        result.setDictType(source.getDictType());
        result.setSort(source.getSort());
        return result;
    }
}
