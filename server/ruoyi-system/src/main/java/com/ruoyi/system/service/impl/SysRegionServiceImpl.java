package com.ruoyi.system.service.impl;

import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import com.ruoyi.common.core.domain.converter.SysRegionConverter;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.service.impl.facility.SysRegionServiceImplFacility;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.system.mapper.SysRegionMapper;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.system.service.ISysRegionService;

import static com.ruoyi.common.constant.RegionConstants.NOT_DELETED;

@Service
public class SysRegionServiceImpl extends ServiceImpl<SysRegionMapper, SysRegion> implements ISysRegionService{
    @Autowired
    private Validator validator;


    @Override
public int updateBatch(List<SysRegion> list) {
return baseMapper.updateBatch(list);
}
    @Override
public int updateBatchUseMultiQuery(List<SysRegion> list) {
return baseMapper.updateBatchUseMultiQuery(list);
}
    @Override
public int batchInsertOrUpdate(List<SysRegion> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysRegion> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    @Override
public int insertOnDuplicateUpdate(SysRegion record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    @Override
public int insertOnDuplicateUpdateSelective(SysRegion record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}

    @Override
    public List<RegionListVo> listRegions() {
        return lambdaQuery().orderByAsc(SysRegion::getOrderNum, SysRegion::getRegionCode).list()
                .stream().map(SysRegionConverter::sysRegionToRegionListVo).toList();
    }

    @Override
    public List<RegionOptionVo> options() {
        return lambdaQuery().select(SysRegion::getRegionCode, SysRegion::getParentCode, SysRegion::getRegionName,
                        SysRegion::getRegionLevel, SysRegion::getStatus, SysRegion::getRegionAbbr,
                        SysRegion::getPostalCode, SysRegion::getCenterLongitude, SysRegion::getCenterLatitude)
                .orderByAsc(SysRegion::getOrderNum, SysRegion::getRegionCode).list()
                .stream().map(SysRegionConverter::sysRegionToRegionOptionVo).toList();
    }

    @Override
    public RegionDetailVo detail(String code) {
        SysRegionServiceImplFacility.checkCode(code, null);
        SysRegion region = SysRegionServiceImplFacility.requireRegion(getById(code));
        return SysRegionConverter.sysRegionToRegionDetailVo(region);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRegion(RegionCreateDto regionCreateDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionCreateDto);
        SysRegion region = SysRegionConverter.regionCreateDtoToSysRegion(regionCreateDto).setVersion(0);
        SysRegionServiceImplFacility.checkCenter(region);
        List<SysRegion> rows = baseMapper.lockRegionAndParent(region.getRegionCode(), region.getParentCode(), NOT_DELETED);
        SysRegionServiceImplFacility.validateHierarchy(region, rows, true);
        try {
            if (!save(region)) {
                throw new ServiceException(ErrorCodeEnums.REGION_CREATE_FAILED);
            }
        } catch (DuplicateKeyException e) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_EXISTS);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editRegion(String code, RegionEditDto regionEditDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionEditDto);
        SysRegionServiceImplFacility.checkCode(code, regionEditDto.getRegionCode());
        SysRegion patch = SysRegionConverter.regionEditDtoToSysRegion(regionEditDto).setRegionCode(code);
        SysRegionServiceImplFacility.checkCenter(patch);
        List<SysRegion> rows = baseMapper.lockRegionAndParent(code, patch.getParentCode(), NOT_DELETED);
        if (SysRegionServiceImplFacility.validateHierarchy(patch, rows, false)) {
            boolean conflict = lambdaQuery().eq(SysRegion::getParentCode, code)
                    .le(SysRegion::getRegionLevel, patch.getRegionLevel()).exists();
            SysRegionServiceImplFacility.checkChildLevel(conflict);
        }
        // 编辑表单可清空资料。仅在此处显式写入 NULL，启停接口仍按非空字段更新。
        boolean updated = lambdaUpdate().eq(SysRegion::getRegionCode, code)
                .set(patch.getRegionAbbr() == null, SysRegion::getRegionAbbr, null)
                .set(patch.getPostalCode() == null, SysRegion::getPostalCode, null)
                .set(patch.getCenterLongitude() == null, SysRegion::getCenterLongitude, null)
                .set(patch.getCenterLatitude() == null, SysRegion::getCenterLatitude, null)
                .update(patch);
        if (!updated) {
            throw new ServiceException(ErrorCodeEnums.REGION_VERSION_CONFLICT);
        }
    }

    @Override
    public void changeStatus(String code, RegionStatusDto regionStatusDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionStatusDto);
        SysRegionServiceImplFacility.checkCode(code, regionStatusDto.getRegionCode());
        if (!updateById(SysRegionConverter.regionStatusDtoToSysRegion(regionStatusDto).setRegionCode(code))) {
            throw new ServiceException(ErrorCodeEnums.REGION_VERSION_CONFLICT);
        }
    }
}
