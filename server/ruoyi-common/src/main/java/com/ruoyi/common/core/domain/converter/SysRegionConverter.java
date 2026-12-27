package com.ruoyi.common.core.domain.converter;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import lombok.experimental.UtilityClass;

/** 转换行政区划编辑请求、状态变更请求和地区选择项。 */
@UtilityClass
public class SysRegionConverter {

    /**
     * 使用行政区划代码作为新地区主键，并整理简称和备注。
     *
     * @param source 新增地区请求
     * @return 包含初始状态和上级代码的地区记录
     */
    public SysRegion regionCreateDtoToSysRegion(RegionCreateDto source) {
        SysRegion target = new SysRegion();
        target.setId(source.getRegionCode());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(StrUtil.emptyToNull(StrUtil.trim(source.getRegionAbbr())));
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setSysRegionId(source.getParentCode());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setStatus(source.getStatus());
        target.setRemark(StrUtil.nullToEmpty(source.getRemark()));
        return target;
    }

    /**
     * 提取地区可编辑字段，保留版本号，地区代码由服务层绑定。
     *
     * @param source 地区编辑请求
     * @return 不含主键和启停状态的更新记录
     */
    public SysRegion regionEditDtoToSysRegion(RegionEditDto source) {
        SysRegion target = new SysRegion();
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(StrUtil.emptyToNull(StrUtil.trim(source.getRegionAbbr())));
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setSysRegionId(source.getParentCode());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setRemark(StrUtil.nullToEmpty(source.getRemark()));
        target.setVersion(source.getVersion());
        return target;
    }

    /**
     * 提取地区启停操作使用的状态和版本号。
     *
     * @param source 地区状态变更请求
     * @return 待绑定地区代码的状态更新记录
     */
    public SysRegion regionStatusDtoToSysRegion(RegionStatusDto source) {
        SysRegion target = new SysRegion();
        target.setStatus(source.getStatus());
        target.setVersion(source.getVersion());
        return target;
    }

    /**
     * 提取地区列表所需的展示字段。
     *
     * @param source 地区实体
     * @return 地区列表项
     */
    public RegionListVo sysRegionToRegionListVo(SysRegion source) {
        RegionListVo target = new RegionListVo();
        target.setRegionCode(source.getId());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(source.getRegionAbbr());
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getSysRegionId());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setStatus(source.getStatus());
        target.setRemark(source.getRemark());
        target.setVersion(source.getVersion());
        target.setCreateBy(source.getCreateBy());
        target.setCreateTime(source.getCreateTime());
        target.setUpdateBy(source.getUpdateBy());
        target.setUpdateTime(source.getUpdateTime());
        return target;
    }

    /**
     * 将地区实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 地区实体
     * @return 地区详情
     */
    public RegionDetailVo sysRegionToRegionDetailVo(SysRegion source) {
        RegionDetailVo target = new RegionDetailVo();
        target.setRegionCode(source.getId());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(source.getRegionAbbr());
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getSysRegionId());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setStatus(source.getStatus());
        target.setRemark(source.getRemark());
        target.setVersion(source.getVersion());
        return target;
    }

    /**
     * 提取地区选择器需要的字段。
     *
     * @param source 地区实体
     * @return 地区选项
     */
    public RegionOptionVo sysRegionToRegionOptionVo(SysRegion source) {
        RegionOptionVo target = new RegionOptionVo();
        target.setRegionCode(source.getId());
        target.setParentCode(source.getSysRegionId());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(source.getRegionAbbr());
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setRegionLevel(source.getRegionLevel());
        target.setStatus(source.getStatus());
        return target;
    }
}
