package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;

import java.util.List;

/**
 * 管理通知公告及正文图片引用，删除公告时清理已读记录。
 *
 * @author ruoyi
 */
public interface ISysNoticeService extends IService<SysNotice> {
    /**
     * 根据编号读取含正文的通知公告。
     *
     * @param noticeId 公告编号
     * @return 公告详情，不存在时返回 null
     */
    public SysNotice selectNoticeById(String noticeId);

    /**
     * 分页查询通知公告。
     *
     * @param notice 通知公告筛选条件
     * @param page 请求页码和每页条数
     * @return 填入通知公告列表和总数的分页对象
     */
    public IPage<SysNotice> selectNoticeList(SysNoticeQueryPojo notice, IPage<SysNotice> page);

    /**
     * 新增通知公告并登记正文中的图片引用。
     *
     * @param notice 待发布或保存的公告
     * @return 新增成功时返回 1
     */
    public int insertNotice(SysNotice notice);

    /**
     * 按版本更新公告，提交了正文时同步替换图片引用。
     *
     * @param notice 带编号和原版本号的公告资料
     * @return 更新成功时返回 1
     */
    public int updateNotice(SysNotice notice);

    /**
     * 删除单条公告，同时移除阅读记录和文件引用。
     *
     * @param noticeId 公告编号
     * @return 实际删除的公告数
     */
    public int deleteNoticeById(String noticeId);

    /**
     * 批量逻辑删除公告并清理阅读记录、解除文件引用，任一公告未删除时回滚。
     *
     * @param noticeIds 公告编号数组
     * @return 去重后实际删除的公告数
     */
    public int deleteNoticeByIds(String[] noticeIds);

    /**
     * 批量插入通知公告，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysNotice> list);

    /**
     * 按主键批量物理删除通知公告，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的通知公告主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新通知公告，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysNotice> list);

    /**
     * 批量新增通知公告，空值字段使用数据库列的默认值。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysNotice> list);

    /**
     * 插入通知公告，遇到重复键时更新已存在的记录。本方法不写入公告正文。
     *
     * @param record 待写入的通知公告
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysNotice record);

    /**
     * 仅使用有值的字段插入通知公告，遇到重复键时更新相应字段。
     *
     * @param record 待写入的通知公告，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysNotice record);

    /**
     * 插入包含公告正文的通知公告，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的通知公告
     * @return 数据库返回的受影响行数
     */
    int insertOrUpdateWithBLOBs(SysNotice record);
}
