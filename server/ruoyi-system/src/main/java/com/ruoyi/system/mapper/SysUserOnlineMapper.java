package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import org.apache.ibatis.annotations.Param;

import java.util.List;


public interface SysUserOnlineMapper extends BaseMapper<SysUserOnline> {
    int batchInsertOrUpdate(@Param("list") List<SysUserOnline> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysUserOnline> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUserOnline> list);

    int insertOnDuplicateUpdate(SysUserOnline record);

    int insertOnDuplicateUpdateSelective(SysUserOnline record);

    int insertOrUpdateWithBLOBs(SysUserOnline record);
}