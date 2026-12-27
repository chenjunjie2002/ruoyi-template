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

/** 映射字典项的查询条件、编辑资料、可选项和导出行。 */
@UtilityClass
public class SysDictDataConverter {

    /**
     * 提取字典数据列表请求中的筛选条件。
     *
     * @param source 字典数据列表请求
     * @return 供字典数据查询使用的条件对象
     */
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

    /**
     * 提取字典数据导出请求中的筛选条件。
     *
     * @param source 字典数据导出请求
     * @return 供字典数据查询使用的条件对象
     */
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

    /**
     * 从新增表单提取字典数据的可写字段。
     *
     * @param source 字典数据新增请求
     * @return 待新增的字典数据实体
     */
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

    /**
     * 将字典数据编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 字典数据编辑请求
     * @return 带主键和版本号的字典数据实体
     */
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

    /**
     * 提取字典数据列表所需的展示字段。
     *
     * @param source 字典数据实体
     * @return 字典数据列表项，源对象为空时返回 null
     */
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

    /**
     * 将字典数据实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 字典数据实体
     * @return 字典数据详情，源对象为空时返回 null
     */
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

    /**
     * 提取字典数据选择器需要的字段。
     *
     * @param source 字典数据实体
     * @return 字典数据选项，源对象为空时返回 null
     */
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

    /**
     * 按 Excel 模板组装字典数据导出行。
     *
     * @param source 字典数据实体
     * @return 一行字典数据导出数据
     */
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
