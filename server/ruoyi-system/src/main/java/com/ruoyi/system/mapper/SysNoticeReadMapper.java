package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公告已读记录 数据层
 *
 * @author ruoyi
 */
public interface SysNoticeReadMapper extends BaseMapper<SysNoticeRead> {
    List<String> lockPublishedNotices(@Param("ids") List<String> ids);

    int insertNoticeReadBatch(@Param("records") List<SysNoticeRead> records, @Param("operator") String operator);

    int selectUnreadCount(@Param("userId") String userId);

    List<SysNotice> selectNoticeListWithReadStatus(@Param("userId") String userId, @Param("limit") int limit);

    List<SysNoticeReadUserVo> selectReadUsersByNoticeId(@Param("query") SysNoticeReadQueryPojo query,
                                                        @Param("page") IPage<SysNoticeReadUserVo> page);

    int batchInsertOrUpdate(@Param("list") List<SysNoticeRead> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysNoticeRead> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysNoticeRead> list);

    int insertOnDuplicateUpdate(SysNoticeRead record);

    int insertOnDuplicateUpdateSelective(SysNoticeRead record);
}
