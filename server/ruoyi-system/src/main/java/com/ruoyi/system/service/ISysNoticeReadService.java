package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;

import java.util.List;

/**
 * 公告已读记录 服务层
 *
 * @author ruoyi
 */
public interface ISysNoticeReadService extends IService<SysNoticeRead> {
    /**
     * 标记已读（幂等，重复调用不报错）
     *
     * @param noticeId 公告ID
     * @param userId   用户ID
     */
    public void markRead(String noticeId, String userId);

    /**
     * 查询某用户未读公告数量
     *
     * @param userId 用户ID
     * @return 未读数量
     */
    public int selectUnreadCount(String userId);

    /**
     * 查询公告列表并标记当前用户已读状态（用于首页展示）
     *
     * @param userId 用户ID
     * @param limit  最多返回条数
     * @return 带 isRead 标记的公告列表
     */
    public List<SysNotice> selectNoticeListWithReadStatus(String userId, int limit);

    /**
     * 批量标记已读
     *
     * @param userId    用户ID
     * @param noticeIds 公告ID数组
     */
    public void markReadBatch(String userId, String[] noticeIds);

    /**
     * 查询已阅读某公告的用户列表
     *
     * @param noticeReadDto 公告及已读用户筛选条件
     * @return 已读用户列表
     */
    public IPage<SysNoticeReadUserVo> selectReadUsersByNoticeId(SysNoticeReadQueryPojo noticeReadDto, IPage<SysNoticeReadUserVo> page);

    /**
     * 删除公告时清理对应已读记录
     *
     * @param noticeIds 公告ID数组
     */
    public void deleteByNoticeIds(String[] noticeIds);

    int batchInsertOrUpdate(List<SysNoticeRead> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysNoticeRead> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysNoticeRead> list);

    int insertOnDuplicateUpdate(SysNoticeRead record);

    int insertOnDuplicateUpdateSelective(SysNoticeRead record);

    SysNoticeTopVo topNotices(String userId);
}
