package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysNoticeMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.ISysNoticeReadService;
import com.ruoyi.system.service.ISysNoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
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
    private ISysFileReferenceService fileReferences;

    @Autowired
    private ISysNoticeReadService noticeReadService;

    /**
     * 查询公告信息
     *
     * @param noticeId 公告ID
     * @return 公告信息
     */
    @Override
    public SysNotice selectNoticeById(String noticeId) {
        return baseMapper.selectNoticeById(noticeId);
    }

    /**
     * 查询公告列表
     *
     * @param notice 公告信息
     * @return 公告集合
     */
    @Override
    public IPage<SysNotice> selectNoticeList(SysNoticeQueryPojo notice, IPage<SysNotice> page) {
        return page.setRecords(baseMapper.selectNoticeList(notice, page));
    }

    /**
     * 新增公告
     *
     * @param notice 公告信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = NOTICE, action = CREATE, idField = SysNotice.Fields.id)
    public int insertNotice(SysNotice notice) {
        int rows = baseMapper.insert(notice);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        fileReferences.replace(FileConstants.NOTICE, notice.getId(), notice.getNoticeContent());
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
    @ChangeAudit(source = NOTICE, action = UPDATE, idField = SysNotice.Fields.id)
    public int updateNotice(SysNotice notice) {
        if (notice.getVersion() == null || baseMapper.updateById(notice) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        if (notice.getNoticeContent() != null) {
            fileReferences.replace(FileConstants.NOTICE, notice.getId(), notice.getNoticeContent());
        }
        return 1;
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
        return deleteNoticeByIds(new String[]{noticeId});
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
        if (noticeIds == null || noticeIds.length == 0 || Arrays.stream(noticeIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(noticeIds).distinct().sorted().toList();
        int rows = baseMapper.update(new SysNotice(), Wrappers.<SysNotice>lambdaUpdate()
                .in(SysNotice::getId, ids)
                .set(SysNotice::getDelFlag, Constants.DELETED)
                .setIncrBy(SysNotice::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        noticeReadService.deleteByNoticeIds(noticeIds);
        fileReferences.release(FileConstants.NOTICE, ids);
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
