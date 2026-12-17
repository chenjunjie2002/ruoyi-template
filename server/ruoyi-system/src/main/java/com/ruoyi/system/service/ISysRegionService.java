package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.baomidou.mybatisplus.extension.service.IService;
public interface ISysRegionService extends IService<SysRegion>{


    int updateBatch(List<SysRegion> list);

    int updateBatchUseMultiQuery(List<SysRegion> list);

    int batchInsertOrUpdate(List<SysRegion> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysRegion> list);

    int insertOnDuplicateUpdate(SysRegion record);

    int insertOnDuplicateUpdateSelective(SysRegion record);


    List<RegionListVo> listRegions();

    List<RegionOptionVo> options();

    RegionDetailVo detail(String code);

    void addRegion(RegionCreateDto regionCreateDto);

    void editRegion(String code, RegionEditDto regionEditDto);

    void changeStatus(String code, RegionStatusDto regionStatusDto);
}
