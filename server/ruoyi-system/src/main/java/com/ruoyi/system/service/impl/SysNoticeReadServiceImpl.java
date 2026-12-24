package com.ruoyi.system.service.impl;

import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import com.ruoyi.common.core.domain.converter.SysNoticeConverter;
import com.ruoyi.common.constant.UserConstants;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.system.mapper.SysNoticeReadMapper;
import com.ruoyi.system.service.ISysNoticeReadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 公告已读记录 服务层实现
 *
 * @author ruoyi
 */
@Service
public class SysNoticeReadServiceImpl extends ServiceImpl<SysNoticeReadMapper, SysNoticeRead> implements ISysNoticeReadService {
    @Autowired
    private SysNoticeReadMapper noticeReadMapper;

    /**
     * 标记已读
     */
    @Override
    public void markRead(String noticeId, String userId) {
        SysNoticeRead record = new SysNoticeRead();
        record.setNoticeId(noticeId);
        record.setUserId(userId);
        record.setReadId(IdWorker.getIdStr());
        noticeReadMapper.insertNoticeRead(record);
    }

    /**
     * 查询某用户未读公告数量
     */
    @Override
    public int selectUnreadCount(String userId) {
        return noticeReadMapper.selectUnreadCount(userId);
    }

    /**
     * 查询公告列表并标记当前用户已读状态
     */
    @Override
    public List<SysNotice> selectNoticeListWithReadStatus(String userId, int limit) {
        return noticeReadMapper.selectNoticeListWithReadStatus(userId, limit);
    }

    /**
     * 批量标记已读
     */
    @Override
    public void markReadBatch(String userId, String[] noticeIds) {
        if (noticeIds == null || noticeIds.length == 0) {
            return;
        }
        List<SysNoticeRead> records = Arrays.stream(noticeIds).distinct().map(noticeId -> {
            SysNoticeRead record = new SysNoticeRead();
            record.setReadId(IdWorker.getIdStr());
            record.setNoticeId(noticeId);
            record.setUserId(userId);
            return record;
        }).toList();
        noticeReadMapper.insertNoticeReadBatch(records);
    }

    /**
     * 查询已阅读某公告的用户列表
     */
    @Override
    public List<SysNoticeReadUserVo> selectReadUsersByNoticeId(SysNoticeRead noticeReadDto) {
        return noticeReadMapper.selectReadUsersByNoticeId(noticeReadDto);
    }

    /**
     * 删除公告时清理对应已读记录
     */
    @Override
    public void deleteByNoticeIds(String[] noticeIds) {
        noticeReadMapper.deleteByNoticeIds(noticeIds);
    }

    @Override
    public int batchInsertOrUpdate(List<SysNoticeRead> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysNoticeRead> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysNoticeRead> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysNoticeRead record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysNoticeRead record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public SysNoticeTopVo topNotices(String userId) {
        List<SysNotice> notices = selectNoticeListWithReadStatus(userId, UserConstants.NOTICE_TOP_LIMIT);
        return new SysNoticeTopVo()
                .setNotices(notices.stream().map(SysNoticeConverter::sysNoticeToSysNoticeTopVoNoticeVo).toList())
                .setUnreadCount(notices.stream().filter(notice -> !notice.getIsRead()).count());
    }
}
