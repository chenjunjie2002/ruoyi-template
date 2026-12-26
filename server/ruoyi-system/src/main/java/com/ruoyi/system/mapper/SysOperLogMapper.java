package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.ResultHandler;

import java.util.List;

/**
 * 操作日志 数据层
 *
 * @author ruoyi
 */
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
    List<SysOperLog> selectOperLogList(@Param("query") SysOperLogQueryPojo query, @Param("page") IPage<SysOperLog> page);

    /**
     * 逐条消费完整报文。
     */
    void exportOperLogs(@Param("query") SysOperLogQueryPojo query, ResultHandler<SysOperLog> rows);

    int batchInsertOrUpdate(@Param("list") List<SysOperLog> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysOperLog> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysOperLog> list);

    int insertOnDuplicateUpdate(SysOperLog record);

    int insertOnDuplicateUpdateSelective(SysOperLog record);

    int insertOrUpdateWithBLOBs(SysOperLog record);
}
