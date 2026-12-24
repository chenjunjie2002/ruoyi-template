package com.ruoyi.system.mapper;

import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公告已读记录 数据层
 *
 * @author ruoyi
 */
public interface SysNoticeReadMapper extends BaseMapper<SysNoticeRead> {
    /**
     * 新增已读记录（忽略重复）
     *
     * @param noticeRead 已读记录
     * @return 结果
     */
    public int insertNoticeRead(SysNoticeRead noticeRead);

    /**
     * 查询某用户未读公告数量
     *
     * @param userId 用户ID
     * @return 未读数量
     */
    public int selectUnreadCount(@Param("userId") String userId);

    /**
     * 查询某用户是否已读某公告
     *
     * @param noticeId 公告ID
     * @param userId   用户ID
     * @return 已读记录数（0未读 1已读）
     */
    public int selectIsRead(@Param("noticeId") String noticeId, @Param("userId") String userId);

    /**
     * 批量标记已读
     *
     * @param records 已分配编号的已读记录
     * @return 结果
     */
    public int insertNoticeReadBatch(@Param("records") List<SysNoticeRead> records);

    /**
     * 查询带已读状态的公告列表（SQL层限制条数，一次查询完成）
     *
     * @param userId 用户ID
     * @param limit  最多返回条数
     * @return 带 isRead 标记的公告列表
     */
    public List<SysNotice> selectNoticeListWithReadStatus(@Param("userId") String userId, @Param("limit") int limit);

    /**
     * 查询已阅读某公告的用户列表
     *
     * @param noticeReadDto 公告及已读用户筛选条件
     * @return 已读用户列表
     */
    public List<SysNoticeReadUserVo> selectReadUsersByNoticeId(SysNoticeRead noticeReadDto);

    /**
     * 公告删除时清理对应已读记录
     *
     * @param noticeIds 公告ID数组
     * @return 结果
     */
    public int deleteByNoticeIds(@Param("noticeIds") String[] noticeIds);

    int batchInsertOrUpdate(@Param("list") List<SysNoticeRead> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysNoticeRead> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysNoticeRead> list);

    int insertOnDuplicateUpdate(SysNoticeRead record);

    int insertOnDuplicateUpdateSelective(SysNoticeRead record);
}
