package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.FileBusinessType;
import com.ruoyi.common.enums.NoticeStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.SysNoticeMapper;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.ISysNoticeReadService;
import com.ruoyi.system.service.ISysNoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 管理通知公告及正文图片引用，删除公告时清理已读记录。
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
     * 根据编号读取含正文的通知公告。
     *
     * @param noticeId 公告编号
     * @return 公告详情，不存在或已关闭且无公告管理权限时返回 null
     */
    @Override
    public SysNotice selectNoticeById(String noticeId) {
        SysNotice notice = baseMapper.selectNoticeById(noticeId);
        if (notice == null || NoticeStatus.NORMAL.getValue().equals(notice.getStatus())) {
            return notice;
        }
        if (SecurityUtils.hasPermi(FileConstants.NOTICE_QUERY) || SecurityUtils.hasPermi("system:notice:list")
                || SecurityUtils.hasPermi(FileConstants.NOTICE_EDIT)) {
            return notice;
        }
        return null;
    }

    /**
     * 分页查询通知公告。
     *
     * @param notice 通知公告筛选条件
     * @param page 请求页码和每页条数
     * @return 填入通知公告列表和总数的分页对象
     */
    @Override
    public IPage<SysNotice> selectNoticeList(SysNoticeQueryPojo notice, IPage<SysNotice> page) {
        return page.setRecords(baseMapper.selectNoticeList(notice, page));
    }

    /**
     * 新增通知公告并登记正文中的图片引用。
     *
     * @param notice 待发布或保存的公告
     * @return 新增成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.NOTICE, objectType = ChangeObjectType.NOTICE, action = ChangeAction.CREATE,
            idField = SysNotice.Fields.id)
    public int insertNotice(SysNotice notice) {
        int rows = baseMapper.insert(notice);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        fileReferences.replace(FileBusinessType.NOTICE.getValue(), notice.getId(), notice.getNoticeContent());
        return rows;
    }

    /**
     * 按版本更新公告，提交了正文时同步替换图片引用。
     *
     * @param notice 带编号和原版本号的公告资料
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.NOTICE, objectType = ChangeObjectType.NOTICE, action = ChangeAction.UPDATE,
            idField = SysNotice.Fields.id)
    public int updateNotice(SysNotice notice) {
        if (notice.getVersion() == null || baseMapper.updateById(notice) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        if (notice.getNoticeContent() != null) {
            fileReferences.replace(FileBusinessType.NOTICE.getValue(), notice.getId(), notice.getNoticeContent());
        }
        return 1;
    }

    /**
     * 删除单条公告，同时移除阅读记录和文件引用。
     *
     * @param noticeId 公告编号
     * @return 实际删除的公告数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.NOTICE, objectType = ChangeObjectType.NOTICE, action = ChangeAction.DELETE)
    public int deleteNoticeById(String noticeId) {
        return deleteNoticeByIds(new String[]{noticeId});
    }

    /**
     * 批量逻辑删除公告并清理阅读记录、解除文件引用，任一公告未删除时回滚。
     *
     * @param noticeIds 公告编号数组
     * @return 去重后实际删除的公告数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.NOTICE, objectType = ChangeObjectType.NOTICE, action = ChangeAction.DELETE)
    public int deleteNoticeByIds(String[] noticeIds) {
        if (noticeIds == null || noticeIds.length == 0 || Arrays.stream(noticeIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(noticeIds).distinct().sorted().toList();
        int rows = baseMapper.update(new SysNotice(), Wrappers.<SysNotice>lambdaUpdate()
                .in(SysNotice::getId, ids)
                .set(SysNotice::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysNotice::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        noticeReadService.deleteByNoticeIds(noticeIds);
        fileReferences.release(FileBusinessType.NOTICE.getValue(), ids);
        return rows;
    }

    /**
     * 批量插入通知公告，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysNotice> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除通知公告，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的通知公告主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新通知公告，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysNotice> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增通知公告，空值字段使用数据库列的默认值。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysNotice> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入通知公告，遇到重复键时更新已存在的记录。本方法不写入公告正文。
     *
     * @param record 待写入的通知公告
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysNotice record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入通知公告，遇到重复键时更新相应字段。
     *
     * @param record 待写入的通知公告，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysNotice record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 插入包含公告正文的通知公告，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的通知公告
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOrUpdateWithBLOBs(SysNotice record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }
}
