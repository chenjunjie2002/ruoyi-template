package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysRegion;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysRegionMapper extends BaseMapper<SysRegion> {
    List<SysRegion> lockRegionAndParent(@Param("code") String code, @Param("parent") String parent,
                                        @Param("active") String active);

    int updateBatch(@Param("list") List<SysRegion> list);

    int updateBatchUseMultiQuery(@Param("list") List<SysRegion> list);

    int batchInsertOrUpdate(@Param("list") List<SysRegion> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysRegion> list);

    int insertOnDuplicateUpdate(SysRegion record);

    int insertOnDuplicateUpdateSelective(SysRegion record);
}