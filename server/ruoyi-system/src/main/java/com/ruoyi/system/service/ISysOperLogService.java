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
 * 操作日志 服务层
 *
 * @author ruoyi
 */
public interface ISysOperLogService extends IService<SysOperLog> {
    /**
     * 新增操作日志
     *
     * @param operLog 操作日志对象
     */
    public void insertOperlog(SysOperLog operLog);

    /**
     * 查询系统操作日志集合
     *
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    public List<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog);

    public IPage<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog, IPage<SysOperLog> page);

    /**
     * 批量删除系统操作日志
     *
     * @param operIds 需要删除的操作日志ID
     * @return 结果
     */
    public int deleteOperLogByIds(String[] operIds);

    /**
     * 查询操作日志详细
     *
     * @param operId 操作ID
     * @return 操作日志对象
     */
    public SysOperLog selectOperLogById(String operId);

    /**
     * 清空操作日志
     */
    int cleanOperLog();

    List<SysOperLog> selectTrace(String traceId);

    void exportOperLogs(HttpServletResponse response, SysOperLogExportDto sysOperLogExportDto) throws IOException;

    int batchInsertOrUpdate(List<SysOperLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysOperLog> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysOperLog> list);

    int insertOnDuplicateUpdate(SysOperLog record);

    int insertOnDuplicateUpdateSelective(SysOperLog record);

    int insertOrUpdateWithBLOBs(SysOperLog record);
}
