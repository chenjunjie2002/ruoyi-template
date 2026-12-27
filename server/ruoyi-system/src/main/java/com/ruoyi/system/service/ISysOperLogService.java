package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * 记录操作日志，查询调用链并导出日志明细。
 *
 * @author ruoyi
 */
public interface ISysOperLogService extends IService<SysOperLog> {
    /**
     * 保存操作日志，重复投递相同编号时保留原记录及其清除标记。
     *
     * @param operLog 包含预分配编号的操作日志
     */
    public void insertOperlog(SysOperLog operLog);

    /**
     * 按条件查询全部操作日志摘要，用于导出等不分页的场景。
     *
     * @param operLog 操作日志摘要筛选条件
     * @return 匹配的操作日志摘要列表
     */
    public List<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog);

    /**
     * 分页查询操作日志摘要。
     *
     * @param operLog 操作日志摘要筛选条件
     * @param page 请求页码和每页条数
     * @return 填入操作日志摘要列表和总数的分页对象
     */
    public IPage<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog, IPage<SysOperLog> page);

    /**
     * 仅删除指定编号中允许清除的操作日志。
     *
     * @param operIds 操作日志编号数组
     * @return 实际删除的日志数，未指定编号时为零
     */
    public int deleteOperLogByIds(String[] operIds);

    /**
     * 按编号读取完整操作日志并校验记录存在。
     *
     * @param operId 操作日志编号
     * @return 包含请求和响应等报文的操作日志详情
     */
    public SysOperLog selectOperLogById(String operId);

    /**
     * 清除所有允许删除的操作日志，保留受保护记录。
     *
     * @return 实际删除的日志数
     */
    int cleanOperLog();

    /**
     * 按链路编号查询调用节点摘要及父节点和前序节点关系。
     *
     * @param traceId 调用链路编号
     * @return 按操作时间和编号升序排列的节点摘要
     */
    List<SysOperLog> selectTrace(String traceId);

    /**
     * 逐条导出操作日志到 Excel，分表写入摘要和报文明细并拆分长文本。
     *
     * @param response 接收 Excel 附件的 HTTP 响应
     * @param sysOperLogExportDto 操作日志导出筛选条件
     * @throws IOException 获取或写入响应输出流失败
     */
    void exportOperLogs(HttpServletResponse response, SysOperLogExportDto sysOperLogExportDto) throws IOException;

    /**
     * 批量插入操作日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysOperLog> list);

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
    int updateBatch(List<SysOperLog> list);

    /**
     * 批量新增操作日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysOperLog> list);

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
