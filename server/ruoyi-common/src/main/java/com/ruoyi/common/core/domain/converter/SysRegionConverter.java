package com.ruoyi.common.core.domain.converter;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysRegionConverter {

    public SysRegion regionCreateDtoToSysRegion(RegionCreateDto source) {
        SysRegion target = new SysRegion();
        target.setRegionCode(source.getRegionCode());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(StrUtil.emptyToNull(StrUtil.trim(source.getRegionAbbr())));
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getParentCode());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setStatus(source.getStatus());
        target.setRemark(StrUtil.nullToEmpty(source.getRemark()));
        return target;
    }

    public SysRegion regionEditDtoToSysRegion(RegionEditDto source) {
        SysRegion target = new SysRegion();
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(StrUtil.emptyToNull(StrUtil.trim(source.getRegionAbbr())));
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getParentCode());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setRemark(StrUtil.nullToEmpty(source.getRemark()));
        target.setVersion(source.getVersion());
        return target;
    }

    public SysRegion regionStatusDtoToSysRegion(RegionStatusDto source) {
        SysRegion target = new SysRegion();
        target.setStatus(source.getStatus());
        target.setVersion(source.getVersion());
        return target;
    }

    public RegionListVo sysRegionToRegionListVo(SysRegion source) {
        RegionListVo target = new RegionListVo();
        target.setRegionCode(source.getRegionCode());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(source.getRegionAbbr());
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getParentCode());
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

    public RegionDetailVo sysRegionToRegionDetailVo(SysRegion source) {
        RegionDetailVo target = new RegionDetailVo();
        target.setRegionCode(source.getRegionCode());
        target.setRegionName(source.getRegionName());
        target.setRegionAbbr(source.getRegionAbbr());
        target.setPostalCode(source.getPostalCode());
        target.setCenterLongitude(source.getCenterLongitude());
        target.setCenterLatitude(source.getCenterLatitude());
        target.setParentCode(source.getParentCode());
        target.setRegionLevel(source.getRegionLevel());
        target.setOrderNum(source.getOrderNum());
        target.setStatus(source.getStatus());
        target.setRemark(source.getRemark());
        target.setVersion(source.getVersion());
        return target;
    }

    public RegionOptionVo sysRegionToRegionOptionVo(SysRegion source) {
        RegionOptionVo target = new RegionOptionVo();
        target.setRegionCode(source.getRegionCode());
        target.setParentCode(source.getParentCode());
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
