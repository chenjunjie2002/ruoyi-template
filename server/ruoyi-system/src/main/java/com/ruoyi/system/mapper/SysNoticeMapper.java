package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 保存通知公告，按查询用途读取公告列表或含正文的详情。
 *
 * @author ruoyi
 */
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
    /**
     * 按条件查询通知公告。
     *
     * @param query 通知公告筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的通知公告列表
     */
    List<SysNotice> selectNoticeList(@Param("query") SysNoticeQueryPojo query, @Param("page") IPage<SysNotice> page);

    /**
     * 读取公告详情并将正文解码为 UTF-8 文本。
     *
     * @param id 公告编号
     * @return 包含正文的公告，不存在时返回 null
     */
    SysNotice selectNoticeById(@Param("id") String id);

    /**
     * 批量插入通知公告，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysNotice> list);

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
    int updateBatch(@Param("list") List<SysNotice> list);

    /**
     * 批量新增通知公告，空值字段使用数据库列的默认值。
     *
     * @param list 非空的通知公告列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysNotice> list);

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
