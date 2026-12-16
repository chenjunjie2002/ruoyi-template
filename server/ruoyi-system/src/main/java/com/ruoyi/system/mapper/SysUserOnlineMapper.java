package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.system.domain.SysUserOnline;
import java.util.List;
import org.apache.ibatis.annotations.Param;


public interface SysUserOnlineMapper extends BaseMapper<SysUserOnline> {
    int batchInsertOrUpdate(@Param("list") List<SysUserOnline> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysUserOnline> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUserOnline> list);

    int insertOnDuplicateUpdate(SysUserOnline record);

    int insertOnDuplicateUpdateSelective(SysUserOnline record);

    int insertOrUpdateWithBLOBs(SysUserOnline record);
}