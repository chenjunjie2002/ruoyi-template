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

/** 映射系统参数的查询条件、编辑资料和导出行。 */
@UtilityClass
public class SysConfigConverter {

    /**
     * 提取系统参数列表请求中的筛选条件。
     *
     * @param source 系统参数列表请求
     * @return 供系统参数查询使用的条件对象
     */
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

    /**
     * 提取系统参数导出请求中的筛选条件。
     *
     * @param source 系统参数导出请求
     * @return 供系统参数查询使用的条件对象
     */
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

    /**
     * 从新增表单提取系统参数的可写字段。
     *
     * @param source 系统参数新增请求
     * @return 待新增的系统参数实体
     */
    public SysConfig sysConfigCreateDtoToSysConfig(SysConfigCreateDto source) {
        SysConfig result = new SysConfig();
        result.setConfigName(source.getConfigName());
        result.setConfigKey(source.getConfigKey());
        result.setConfigValue(source.getConfigValue());
        result.setConfigType(source.getConfigType());
        result.setRemark(source.getRemark());
        return result;
    }

    /**
     * 将系统参数编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 系统参数编辑请求
     * @return 带主键和版本号的系统参数实体
     */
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

    /**
     * 提取系统参数列表所需的展示字段。
     *
     * @param source 系统参数实体
     * @return 系统参数列表项，源对象为空时返回 null
     */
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

    /**
     * 将系统参数实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 系统参数实体
     * @return 系统参数详情，源对象为空时返回 null
     */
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

    /**
     * 按 Excel 模板组装系统参数导出行。
     *
     * @param source 系统参数实体
     * @return 一行系统参数导出数据
     */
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
