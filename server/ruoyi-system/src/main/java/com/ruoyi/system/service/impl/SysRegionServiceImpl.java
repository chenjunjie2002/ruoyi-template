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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import static com.ruoyi.common.constant.RegionConstants.*;

import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.system.mapper.SysRegionMapper;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.system.service.ISysRegionService;
@Service
public class SysRegionServiceImpl extends ServiceImpl<SysRegionMapper, SysRegion> implements ISysRegionService{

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
                        SysRegion::getRegionLevel, SysRegion::getStatus)
                .orderByAsc(SysRegion::getOrderNum, SysRegion::getRegionCode).list()
                .stream().map(SysRegionConverter::sysRegionToRegionOptionVo).toList();
    }

    @Override
    public RegionDetailVo detail(String code) {
        SysRegionServiceImplFacility.checkCode(code, null);
        SysRegion region = getById(code);
        if (region == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_NOT_FOUND);
        }
        return SysRegionConverter.sysRegionToRegionDetailVo(region);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRegion(RegionCreateDto regionCreateDto) {
        SysRegion region = SysRegionConverter.regionCreateDtoToSysRegion(regionCreateDto).setVersion(0);
        validateHierarchy(region, true);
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
        SysRegionServiceImplFacility.checkCode(code, regionEditDto.getRegionCode());
        SysRegion patch = SysRegionConverter.regionEditDtoToSysRegion(regionEditDto).setRegionCode(code);
        validateHierarchy(patch, false);
        applyChange(patch);
    }

    private void validateHierarchy(SysRegion region, boolean create) {
        String code = region.getRegionCode();
        List<SysRegion> rows = baseMapper.lockRegionAndParent(code, region.getParentCode(), NOT_DELETED);
        SysRegion current = rows.stream().filter(r -> code.equals(r.getRegionCode())).findFirst().orElse(null);
        if (create && current != null) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_EXISTS);
        }
        if (!create && current == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_NOT_FOUND);
        }
        SysRegion parent = rows.stream().filter(r -> region.getParentCode().equals(r.getRegionCode())).findFirst().orElse(null);
        SysRegionServiceImplFacility.checkParent(region, parent);
        if (!create && !current.getRegionLevel().equals(region.getRegionLevel())
                && lambdaQuery().eq(SysRegion::getParentCode, code)
                    .le(SysRegion::getRegionLevel, region.getRegionLevel()).exists()) {
            throw new ServiceException(ErrorCodeEnums.REGION_CHILD_LEVEL_CONFLICT);
        }
    }

    @Override
    public void changeStatus(String code, RegionStatusDto regionStatusDto) {
        SysRegionServiceImplFacility.checkCode(code, regionStatusDto.getRegionCode());
        applyChange(SysRegionConverter.regionStatusDtoToSysRegion(regionStatusDto).setRegionCode(code));
    }

    private void applyChange(SysRegion patch) {
        if (!updateById(patch)) {
            throw new ServiceException(ErrorCodeEnums.REGION_VERSION_CONFLICT);
        }
    }
}
