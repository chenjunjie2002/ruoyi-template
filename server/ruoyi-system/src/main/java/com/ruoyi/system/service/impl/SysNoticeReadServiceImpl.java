package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysNoticeConverter;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import com.ruoyi.common.enums.DeleteFlag;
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
 * 记录公告阅读状态，查询未读数及已读用户。
 *
 * @author ruoyi
 */
@Service
public class SysNoticeReadServiceImpl extends ServiceImpl<SysNoticeReadMapper, SysNoticeRead> implements ISysNoticeReadService {
    /**
     * 将一条已发布公告标为已读，重复标记保留原阅读时间。
     *
     * @param noticeId 公告编号
     * @param userId 阅读用户编号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(String noticeId, String userId) {
        markReadBatch(userId, new String[]{noticeId});
    }

    /**
     * 统计用户在全部已发布公告中的未读数。
     *
     * @param userId 用户编号
     * @return 全部未读公告数
     */
    @Override
    public int selectUnreadCount(String userId) {
        return baseMapper.selectUnreadCount(userId);
    }

    /**
     * 读取最近发布的公告及指定用户的阅读状态。
     *
     * @param userId 用户编号
     * @param limit 最多返回的公告条数
     * @return 带已读标记的最近公告列表
     */
    @Override
    public List<SysNotice> selectNoticeListWithReadStatus(String userId, int limit) {
        return baseMapper.selectNoticeListWithReadStatus(userId, limit);
    }

    /**
     * 去重并锁定公告后批量标记已读，任一公告关闭或删除时终止整批操作。
     *
     * @param userId 阅读用户编号
     * @param noticeIds 公告编号数组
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
     * 分页查询指定公告的阅读用户明细。
     *
     * @param noticeReadDto 公告编号和用户筛选条件
     * @param page 请求页码和每页条数
     * @return 包含已读用户及阅读时间的分页结果
     */
    @Override
    public IPage<SysNoticeReadUserVo> selectReadUsersByNoticeId(SysNoticeReadQueryPojo noticeReadDto, IPage<SysNoticeReadUserVo> page) {
        return page.setRecords(baseMapper.selectReadUsersByNoticeId(noticeReadDto, page));
    }

    /**
     * 随公告删除批量作废对应的阅读记录并递增版本号。
     *
     * @param noticeIds 已删除的公告编号数组
     */
    @Override
    public void deleteByNoticeIds(String[] noticeIds) {
        if (noticeIds == null || noticeIds.length == 0) {
            return;
        }
        baseMapper.update(new SysNoticeRead(), Wrappers.<SysNoticeRead>lambdaUpdate()
                .in(SysNoticeRead::getSysNoticeId, Arrays.asList(noticeIds))
                .set(SysNoticeRead::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysNoticeRead::getVersion, 1));
    }

    /**
     * 批量插入公告已读记录，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的公告已读记录列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysNoticeRead> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除公告已读记录，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的公告已读记录主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新公告已读记录，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysNoticeRead> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增公告已读记录，空值字段使用数据库列的默认值。
     *
     * @param list 非空的公告已读记录列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysNoticeRead> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入公告已读记录，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的公告已读记录
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysNoticeRead record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入公告已读记录，遇到重复键时更新相应字段。
     *
     * @param record 待写入的公告已读记录，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysNoticeRead record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 获取最近公告并统计所返回公告中的未读数。
     *
     * @param userId 阅读用户编号
     * @return 最近公告列表及列表内未读数
     */
    @Override
    public SysNoticeTopVo topNotices(String userId) {
        List<SysNotice> notices = selectNoticeListWithReadStatus(userId, UserConstants.NOTICE_TOP_LIMIT);
        return new SysNoticeTopVo()
                .setNotices(notices.stream().map(SysNoticeConverter::sysNoticeToSysNoticeTopVoNoticeVo).toList())
                .setUnreadCount(notices.stream().filter((SysNotice notice) -> !notice.getIsRead()).count());
    }
}
