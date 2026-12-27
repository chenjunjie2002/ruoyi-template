package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysNoticeConverter;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.SysNoticeReadMapper;
import com.ruoyi.system.service.ISysNoticeReadService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 公告已读记录 服务层实现
 *
 * @author ruoyi
 */
@Service
public class SysNoticeReadServiceImpl extends ServiceImpl<SysNoticeReadMapper, SysNoticeRead> implements ISysNoticeReadService {
    /**
     * 标记已读
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(String noticeId, String userId) {
        markReadBatch(userId, new String[]{noticeId});
    }

    /**
     * 查询某用户未读公告数量
     */
    @Override
    public int selectUnreadCount(String userId) {
        return baseMapper.selectUnreadCount(userId);
    }

    /**
     * 查询公告列表并标记当前用户已读状态
     */
    @Override
    public List<SysNotice> selectNoticeListWithReadStatus(String userId, int limit) {
        return baseMapper.selectNoticeListWithReadStatus(userId, limit);
    }

    /**
     * 批量标记已读
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markReadBatch(String userId, String[] noticeIds) {
        if (noticeIds == null || noticeIds.length == 0 || Arrays.stream(noticeIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(noticeIds).distinct().sorted().toList();
        List<String> published = baseMapper.lockPublishedNotices(ids);
        if (published.size() != ids.size()) {
            throw new ServiceException("公告已删除或已关闭");
        }
        List<SysNoticeRead> records = published.stream().map((String noticeId) -> new SysNoticeRead()
                .setId(IdWorker.getIdStr()).setSysNoticeId(noticeId).setSysUserId(userId)).toList();
        // 唯一键命中且已读时，MySQL 的受影响行数允许为 0。
        baseMapper.insertNoticeReadBatch(records, SecurityUtils.getUsername());
    }

    /**
     * 查询已阅读某公告的用户列表
     */
    @Override
    public IPage<SysNoticeReadUserVo> selectReadUsersByNoticeId(SysNoticeReadQueryPojo noticeReadDto, IPage<SysNoticeReadUserVo> page) {
        return page.setRecords(baseMapper.selectReadUsersByNoticeId(noticeReadDto, page));
    }

    /**
     * 删除公告时清理对应已读记录
     */
    @Override
    public void deleteByNoticeIds(String[] noticeIds) {
        if (noticeIds == null || noticeIds.length == 0) {
            return;
        }
        baseMapper.update(new SysNoticeRead(), Wrappers.<SysNoticeRead>lambdaUpdate()
                .in(SysNoticeRead::getSysNoticeId, Arrays.asList(noticeIds))
                .set(SysNoticeRead::getDelFlag, Constants.DELETED)
                .setIncrBy(SysNoticeRead::getVersion, 1));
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
                .setUnreadCount(notices.stream().filter((SysNotice notice) -> !notice.getIsRead()).count());
    }
}
