package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.ResultHandler;

import java.util.List;

/**
 * 查询操作日志摘要，为导出逐条读取完整日志和报文。
 *
 * @author ruoyi
 */
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
    /**
     * 按条件查询操作日志摘要。
     *
     * @param query 操作日志摘要筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的操作日志摘要列表
     */
    List<SysOperLog> selectOperLogList(@Param("query") SysOperLogQueryPojo query, @Param("page") IPage<SysOperLog> page);

    /**
     * 按查询条件逐条读取包含完整报文的操作日志，供流式导出。
     *
     * @param query 操作日志导出筛选条件
     * @param rows 逐行接收完整日志的处理器
     */
    void exportOperLogs(@Param("query") SysOperLogQueryPojo query, ResultHandler<SysOperLog> rows);

    /**
     * 批量插入操作日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysOperLog> list);

    /**
     * 按主键批量物理删除操作日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的操作日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新操作日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysOperLog> list);

    /**
     * 批量新增操作日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysOperLog> list);

    /**
     * 插入操作日志，遇到重复键时更新已存在的记录。本方法不写入请求、响应及异常等长文本。
     *
     * @param record 待写入的操作日志
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysOperLog record);

    /**
     * 仅使用有值的字段插入操作日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的操作日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysOperLog record);

    /**
     * 插入包含请求、响应及异常等长文本的操作日志，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的操作日志
     * @return 数据库返回的受影响行数
     */
    int insertOrUpdateWithBLOBs(SysOperLog record);
}
