package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通知公告表 数据层
 *
 * @author ruoyi
 */
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
    List<SysNotice> selectNoticeList(@Param("query") SysNoticeQueryPojo query, @Param("page") IPage<SysNotice> page);

    SysNotice selectNoticeById(@Param("id") String id);

    int batchInsertOrUpdate(@Param("list") List<SysNotice> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysNotice> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysNotice> list);

    int insertOnDuplicateUpdate(SysNotice record);

    int insertOnDuplicateUpdateSelective(SysNotice record);

    int insertOrUpdateWithBLOBs(SysNotice record);
}
