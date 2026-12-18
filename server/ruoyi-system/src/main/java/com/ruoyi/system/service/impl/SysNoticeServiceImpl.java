package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.system.mapper.SysNoticeMapper;
import com.ruoyi.system.mapper.SysNoticeReadMapper;
import com.ruoyi.system.service.ISysNoticeService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 公告 服务层实现
 *
 * @author ruoyi
 */
@Service
public class SysNoticeServiceImpl extends ServiceImpl<SysNoticeMapper, SysNotice> implements ISysNoticeService {
    @Autowired
    private SysNoticeMapper noticeMapper;

    @Autowired
    private ISysFileReferenceService fileReferences;

    @Autowired
    private SysNoticeReadMapper noticeReadMapper;

    /**
     * 查询公告信息
     *
     * @param noticeId 公告ID
     * @return 公告信息
     */
    @Override
    public SysNotice selectNoticeById(String noticeId) {
        return noticeMapper.selectNoticeById(noticeId);
    }

    /**
     * 查询公告列表
     *
     * @param notice 公告信息
     * @return 公告集合
     */
    @Override
    public List<SysNotice> selectNoticeList(SysNotice notice) {
        return noticeMapper.selectNoticeList(notice);
    }

    /**
     * 新增公告
     *
     * @param notice 公告信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = NOTICE, action = CREATE, idField = SysNotice.Fields.noticeId)
    public int insertNotice(SysNotice notice) {
        notice.setNoticeId(IdWorker.getIdStr());
        int rows = noticeMapper.insertNotice(notice);
        if (rows > 0) {
            fileReferences.replace(FileConstants.NOTICE, notice.getNoticeId(), notice.getNoticeContent());
        }
        return rows;
    }

    /**
     * 修改公告
     *
     * @param notice 公告信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = NOTICE, action = UPDATE, idField = SysNotice.Fields.noticeId)
    public int updateNotice(SysNotice notice) {
        int rows = noticeMapper.updateNotice(notice);
        if (rows > 0) {
            fileReferences.replace(FileConstants.NOTICE, notice.getNoticeId(), notice.getNoticeContent());
        }
        return rows;
    }

    /**
     * 删除公告对象
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = NOTICE, action = DELETE)
    public int deleteNoticeById(String noticeId) {
        noticeReadMapper.deleteByNoticeIds(new String[]{noticeId});
        int rows = noticeMapper.deleteNoticeById(noticeId);
        if (rows > 0) {
            fileReferences.release(FileConstants.NOTICE, List.of(noticeId));
        }
        return rows;
    }

    /**
     * 批量删除公告信息
     *
     * @param noticeIds 需要删除的公告ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = NOTICE, action = DELETE)
    public int deleteNoticeByIds(String[] noticeIds) {
        noticeReadMapper.deleteByNoticeIds(noticeIds);
        int rows = noticeMapper.deleteNoticeByIds(noticeIds);
        if (rows > 0) {
            fileReferences.release(FileConstants.NOTICE, List.of(noticeIds));
        }
        return rows;
    }

    @Override
    public int batchInsertOrUpdate(List<SysNotice> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysNotice> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysNotice> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysNotice record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysNotice record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public int insertOrUpdateWithBLOBs(SysNotice record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }
}
