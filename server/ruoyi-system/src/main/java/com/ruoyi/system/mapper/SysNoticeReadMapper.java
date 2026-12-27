package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 登记已发布公告的阅读记录，查询未读统计和已读用户。
 *
 * @author ruoyi
 */
public interface SysNoticeReadMapper extends BaseMapper<SysNoticeRead> {
    /**
     * 按编号顺序对已发布且未删除的公告加共享锁。
     *
     * @param ids 准备标记已读的公告编号
     * @return 当前仍可阅读的公告编号
     */
    List<String> lockPublishedNotices(@Param("ids") List<String> ids);

    /**
     * 批量登记已读状态，重复标记保留首次阅读时间，已删除的记录可重新生效。
     *
     * @param records 用户与公告的已读记录列表
     * @param operator 执行操作的用户名
     * @return 数据库返回的受影响行数
     */
    int insertNoticeReadBatch(@Param("records") List<SysNoticeRead> records, @Param("operator") String operator);

    /**
     * 统计用户尚未阅读的已发布公告。
     *
     * @param userId 用户编号
     * @return 全部未读公告数
     */
    int selectUnreadCount(@Param("userId") String userId);

    /**
     * 查询最近发布的公告及指定用户的阅读状态。
     *
     * @param userId 用户编号
     * @param limit 最多返回的公告条数
     * @return 按创建时间倒序排列且带已读标记的公告
     */
    List<SysNotice> selectNoticeListWithReadStatus(@Param("userId") String userId, @Param("limit") int limit);

    /**
     * 分页查询指定公告的阅读用户和阅读时间。
     *
     * @param query 公告编号及阅读用户筛选条件
     * @param page 请求页码和每页条数
     * @return 匹配的已读用户明细
     */
    List<SysNoticeReadUserVo> selectReadUsersByNoticeId(@Param("query") SysNoticeReadQueryPojo query,
                                                        @Param("page") IPage<SysNoticeReadUserVo> page);

    /**
     * 批量插入公告已读记录，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的公告已读记录列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysNoticeRead> list);

    /**
     * 按主键批量物理删除公告已读记录，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的公告已读记录主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新公告已读记录，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysNoticeRead> list);

    /**
     * 批量新增公告已读记录，空值字段使用数据库列的默认值。
     *
     * @param list 非空的公告已读记录列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysNoticeRead> list);

    /**
     * 插入公告已读记录，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的公告已读记录
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysNoticeRead record);

    /**
     * 仅使用有值的字段插入公告已读记录，遇到重复键时更新相应字段。
     *
     * @param record 待写入的公告已读记录，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysNoticeRead record);
}
