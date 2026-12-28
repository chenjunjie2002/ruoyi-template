package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.converter.SysRegionConverter;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysRegionMapper;
import com.ruoyi.system.service.ISysRegionService;
import com.ruoyi.system.service.impl.facility.SysRegionServiceImplFacility;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 按行政区划代码维护地区层级和启停状态。 */
@Service
public class SysRegionServiceImpl extends ServiceImpl<SysRegionMapper, SysRegion> implements ISysRegionService{
    @Autowired
    private Validator validator;

    /**
     * 按主键批量更新地区，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int updateBatch(List<SysRegion> list) {
return baseMapper.updateBatch(list);
}
    /**
     * 逐条拼接地区更新语句，仅写入有值的字段。
     *
     * @param list 非空地区列表，每项需有主键和至少一个更新值
     * @return 驱动返回的更新计数
     */
    @Override
public int updateBatchUseMultiQuery(List<SysRegion> list) {
return baseMapper.updateBatchUseMultiQuery(list);
}
    /**
     * 批量插入地区，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
public int batchInsertOrUpdate(List<SysRegion> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    /**
     * 按主键批量物理删除地区，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的地区主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    /**
     * 批量新增地区，空值字段使用数据库列的默认值。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数
     */
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysRegion> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    /**
     * 插入地区，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的地区
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdate(SysRegion record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    /**
     * 仅使用有值的字段插入地区，遇到重复键时更新相应字段。
     *
     * @param record 待写入的地区，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
public int insertOnDuplicateUpdateSelective(SysRegion record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}

    /**
     * 查询未删除的各级行政区划。
     *
     * @return 按显示顺序和行政区划代码排序的地区列表
     */
    @Override
    public List<RegionListVo> listRegions() {
        return lambdaQuery().orderByAsc(SysRegion::getOrderNum, SysRegion::getId).list()
                .stream().map(SysRegionConverter::sysRegionToRegionListVo).toList();
    }

    /**
     * 查询地区选择器所需的层级、状态、邮编及中心点等信息。
     *
     * @return 按显示顺序和行政区划代码排序的地区选项
     */
    @Override
    public List<RegionOptionVo> options() {
        return lambdaQuery().select(SysRegion::getId, SysRegion::getSysRegionId, SysRegion::getRegionName,
                        SysRegion::getRegionLevel, SysRegion::getStatus, SysRegion::getRegionAbbr,
                        SysRegion::getPostalCode, SysRegion::getCenterLongitude, SysRegion::getCenterLatitude)
                .orderByAsc(SysRegion::getOrderNum, SysRegion::getId).list()
                .stream().map(SysRegionConverter::sysRegionToRegionOptionVo).toList();
    }

    /**
     * 校验行政区划代码并读取地区编辑资料。
     *
     * @param code 行政区划代码
     * @return 包含版本号的地区详情
     */
    @Override
    public RegionDetailVo detail(String code) {
        SysRegionServiceImplFacility.checkCode(code);
        SysRegion region = SysRegionServiceImplFacility.requireRegion(getById(code));
        return SysRegionConverter.sysRegionToRegionDetailVo(region);
    }

    /**
     * 校验行政区划代码、中心点和上下级关系后新增地区。
     *
     * @param regionCreateDto 地区新增请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRegion(RegionCreateDto regionCreateDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionCreateDto);
        SysRegion region = SysRegionConverter.regionCreateDtoToSysRegion(regionCreateDto);
        SysRegionServiceImplFacility.checkCenter(region);
        List<SysRegion> rows = baseMapper.lockRegionAndParent(region.getId(), region.getSysRegionId(), DeleteFlag.ACTIVE.getValue());
        SysRegionServiceImplFacility.validateHierarchy(region, rows, true);
        try {
            if (!save(region)) {
                throw new ServiceException(ErrorCodeEnums.REGION_CREATE_FAILED);
            }
        } catch (DuplicateKeyException e) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_EXISTS);
        }
    }

    /**
     * 锁定并校验行政层级后按版本更新地区，允许清空简称、邮编和中心点。
     *
     * @param regionEditDto 包含区划代码和原版本号的地区编辑请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editRegion(RegionEditDto regionEditDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionEditDto);
        String code = regionEditDto.getRegionCode();
        SysRegionServiceImplFacility.checkCode(code);
        SysRegion patch = SysRegionConverter.regionEditDtoToSysRegion(regionEditDto).setId(code);
        SysRegionServiceImplFacility.checkCenter(patch);
        List<SysRegion> rows = baseMapper.lockRegionAndParent(code, patch.getSysRegionId(), DeleteFlag.ACTIVE.getValue());
        if (SysRegionServiceImplFacility.validateHierarchy(patch, rows, false)) {
            boolean conflict = lambdaQuery().eq(SysRegion::getSysRegionId, code)
                    .le(SysRegion::getRegionLevel, patch.getRegionLevel()).exists();
            SysRegionServiceImplFacility.checkChildLevel(conflict);
        }
        // 编辑表单可清空资料。仅在此处显式写入 NULL，启停接口仍按非空字段更新。
        boolean updated = lambdaUpdate().eq(SysRegion::getId, code)
                .set(patch.getRegionAbbr() == null, SysRegion::getRegionAbbr, null)
                .set(patch.getPostalCode() == null, SysRegion::getPostalCode, null)
                .set(patch.getCenterLongitude() == null, SysRegion::getCenterLongitude, null)
                .set(patch.getCenterLatitude() == null, SysRegion::getCenterLatitude, null)
                .update(patch);
        if (!updated) {
            throw new ServiceException(ErrorCodeEnums.REGION_VERSION_CONFLICT);
        }
    }

    /**
     * 按行政区划代码和版本号调整启停状态。
     *
     * @param regionStatusDto 包含区划代码、目标状态和原版本号的请求
     */
    @Override
    public void changeStatus(RegionStatusDto regionStatusDto) {
        SysRegionServiceImplFacility.checkParameters(validator, regionStatusDto);
        String code = regionStatusDto.getRegionCode();
        SysRegionServiceImplFacility.checkCode(code);
        if (!updateById(SysRegionConverter.regionStatusDtoToSysRegion(regionStatusDto).setId(code))) {
            throw new ServiceException(ErrorCodeEnums.REGION_VERSION_CONFLICT);
        }
    }
}
