package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统访问日志情况信息 数据层
 *
 * @author ruoyi
 */
public interface SysLogininforMapper extends BaseMapper<SysLogininfor> {
    List<SysLogininfor> selectLogininforList(@Param("query") SysLogininforQueryPojo query, @Param("page") IPage<SysLogininfor> page);

    int batchInsertOrUpdate(@Param("list") List<SysLogininfor> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysLogininfor> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysLogininfor> list);

    int insertOnDuplicateUpdate(SysLogininfor record);

    int insertOnDuplicateUpdateSelective(SysLogininfor record);
}
