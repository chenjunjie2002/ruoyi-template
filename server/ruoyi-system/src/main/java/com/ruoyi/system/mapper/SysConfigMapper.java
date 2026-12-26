package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 参数配置 数据层
 *
 * @author ruoyi
 */
public interface SysConfigMapper extends BaseMapper<SysConfig> {
    List<SysConfig> selectConfigList(@Param("query") SysConfigQueryPojo query, @Param("page") IPage<SysConfig> page);

    List<SysConfig> lockForRemoval(@Param("ids") List<String> ids);

    int batchInsertOrUpdate(@Param("list") List<SysConfig> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysConfig> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysConfig> list);

    int insertOnDuplicateUpdate(SysConfig record);

    int insertOnDuplicateUpdateSelective(SysConfig record);
}
