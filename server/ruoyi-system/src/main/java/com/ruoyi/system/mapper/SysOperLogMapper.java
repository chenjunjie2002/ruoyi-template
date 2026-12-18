package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.ResultHandler;

import java.util.List;

/**
 * 操作日志 数据层
 *
 * @author ruoyi
 */
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
    /**
     * 查询系统操作日志集合
     *
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    public List<SysOperLog> selectOperLogList(SysOperLog operLog);

    /** 只供导出使用，逐条消费完整报文。 */
    void exportOperLogs(SysOperLog filter, ResultHandler<SysOperLog> rows);

    int batchInsertOrUpdate(@Param("list") List<SysOperLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysOperLog> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysOperLog> list);

    int insertOnDuplicateUpdate(SysOperLog record);

    int insertOnDuplicateUpdateSelective(SysOperLog record);

    int insertOrUpdateWithBLOBs(SysOperLog record);
}
