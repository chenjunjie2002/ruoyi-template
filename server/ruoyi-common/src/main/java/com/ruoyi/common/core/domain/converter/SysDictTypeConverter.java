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

/** 映射字典类型的查询条件、编辑资料和导出行。 */
@UtilityClass
public class SysDictTypeConverter {

    /**
     * 提取字典类型列表请求中的筛选条件。
     *
     * @param source 字典类型列表请求
     * @return 供字典类型查询使用的条件对象
     */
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

    /**
     * 提取字典类型导出请求中的筛选条件。
     *
     * @param source 字典类型导出请求
     * @return 供字典类型查询使用的条件对象
     */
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

    /**
     * 从新增表单提取字典类型的可写字段。
     *
     * @param source 字典类型新增请求
     * @return 待新增的字典类型实体
     */
    public SysDictType sysDictTypeCreateDtoToSysDictType(SysDictTypeCreateDto source) {
        SysDictType result = new SysDictType();
        result.setDictName(source.getDictName());
        result.setDictType(source.getDictType());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    /**
     * 将字典类型编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 字典类型编辑请求
     * @return 带主键和版本号的字典类型实体
     */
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

    /**
     * 提取字典类型列表所需的展示字段。
     *
     * @param source 字典类型实体
     * @return 字典类型列表项，源对象为空时返回 null
     */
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

    /**
     * 将字典类型实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 字典类型实体
     * @return 字典类型详情，源对象为空时返回 null
     */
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

    /**
     * 提取字典类型选择器需要的字段。
     *
     * @param source 字典类型实体
     * @return 字典类型选项，源对象为空时返回 null
     */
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

    /**
     * 按 Excel 模板组装字典类型导出行。
     *
     * @param source 字典类型实体
     * @return 一行字典类型导出数据
     */
    public SysDictTypeExportPojo sysDictTypeToSysDictTypeExportPojo(SysDictType source) {
        SysDictTypeExportPojo row = new SysDictTypeExportPojo();
        row.setDictId(source.getId());
        row.setDictName(source.getDictName());
        row.setDictType(source.getDictType());
        row.setStatus(ChangeLogConstants.label(SysDictType.Fields.status, source.getStatus()));
        return row;
    }
}
