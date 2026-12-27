package com.ruoyi.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.mapper.SysOperLogMapper;
import com.ruoyi.system.service.ISysOperLogService;
import com.ruoyi.system.service.impl.facility.SysOperLogServiceImplFacility;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.log4j.Log4j2;
import org.apache.ibatis.session.ResultContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 记录操作日志，查询调用链并导出日志明细。
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class SysOperLogServiceImpl extends ServiceImpl<SysOperLogMapper, SysOperLog> implements ISysOperLogService {
    /**
     * 保存操作日志，重复投递相同编号时保留原记录及其清除标记。
     *
     * @param operLog 包含预分配编号的操作日志
     */
    @Override
    public void insertOperlog(SysOperLog operLog) {
        try {
            if (baseMapper.insert(operLog) != 1) {
                throw new ServiceException(ErrorCodeEnums.FAIL);
            }
        } catch (DuplicateKeyException duplicate) {
            // 唯一键只有预分配的 id。重投不得覆盖原记录，尤其不能改变清除标记。
            log.debug("忽略重复操作日志 {}", operLog.getId());
        }
    }

    /**
     * 按条件查询全部操作日志摘要，用于导出等不分页的场景。
     *
     * @param operLog 操作日志摘要筛选条件
     * @return 匹配的操作日志摘要列表
     */
    @Override
    public List<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog) {
        return baseMapper.selectOperLogList(operLog, null);
    }

    /**
     * 分页查询操作日志摘要。
     *
     * @param operLog 操作日志摘要筛选条件
     * @param page 请求页码和每页条数
     * @return 填入操作日志摘要列表和总数的分页对象
     */
    @Override
    public IPage<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog, IPage<SysOperLog> page) {
        return page.setRecords(baseMapper.selectOperLogList(operLog, page));
    }

    /**
     * 仅删除指定编号中允许清除的操作日志。
     *
     * @param operIds 操作日志编号数组
     * @return 实际删除的日志数，未指定编号时为零
     */
    @Override
    public int deleteOperLogByIds(String[] operIds) {
        if (ArrayUtil.isEmpty(operIds)) {
            return 0;
        }
        return baseMapper.delete(Wrappers.<SysOperLog>lambdaQuery()
                .eq(SysOperLog::getClearable, true).in(SysOperLog::getId, (Object[]) operIds));
    }

    /**
     * 按编号读取完整操作日志并校验记录存在。
     *
     * @param operId 操作日志编号
     * @return 包含请求和响应等报文的操作日志详情
     */
    @Override
    public SysOperLog selectOperLogById(String operId) {
        return SysOperLogServiceImplFacility.requireRecord(getById(operId));
    }

    /**
     * 清除所有允许删除的操作日志，保留受保护记录。
     *
     * @return 实际删除的日志数
     */
    @Override
    public int cleanOperLog() {
        return baseMapper.delete(Wrappers.<SysOperLog>lambdaQuery().eq(SysOperLog::getClearable, true));
    }

    /**
     * 按链路编号查询调用节点摘要及父节点和前序节点关系。
     *
     * @param traceId 调用链路编号
     * @return 按操作时间和编号升序排列的节点摘要
     */
    @Override
    public List<SysOperLog> selectTrace(String traceId) {
        return lambdaQuery().select(SysOperLog::getId, SysOperLog::getTraceId, SysOperLog::getParentSysOperLogId,
                        SysOperLog::getPreviousSysOperLogId, SysOperLog::getLogSource, SysOperLog::getTitle,
                        SysOperLog::getServiceName, SysOperLog::getMethod, SysOperLog::getStatus,
                        SysOperLog::getOperTime, SysOperLog::getCostTime, SysOperLog::getHttpStatus,
                        SysOperLog::getBusinessCode, SysOperLog::getClearable)
                .eq(SysOperLog::getTraceId, traceId)
                .orderByAsc(SysOperLog::getOperTime, SysOperLog::getId).list();
    }

    /**
     * 逐条导出操作日志到 Excel，分表写入摘要和报文明细并拆分长文本。
     *
     * @param response 接收 Excel 附件的 HTTP 响应
     * @param sysOperLogExportDto 操作日志导出筛选条件
     * @throws IOException 获取或写入响应输出流失败
     */
    @Override
    public void exportOperLogs(HttpServletResponse response, SysOperLogExportDto sysOperLogExportDto) throws IOException {
        SysOperLogQueryPojo filter = SysOperLogConverter.sysOperLogExportDtoToSysOperLogQueryPojo(sysOperLogExportDto);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        FileUtils.setAttachmentResponseHeader(response, "操作日志.xlsx");
        try (ExcelWriter writer = EasyExcel.write(response.getOutputStream()).autoCloseStream(false).build()) {
            WriteSheet summary = SysOperLogServiceImplFacility.summarySheet(0);
            writer.write(List.of(), summary);
            AtomicLong detailRows = new AtomicLong();
            baseMapper.exportOperLogs(filter, (ResultContext<? extends SysOperLog> row) -> {
                SysOperLog entry = row.getResultObject();
                long index = row.getResultCount() - 1L;
                WriteSheet sheet = index < OperLogConstants.SHEET_DATA_ROWS
                        ? summary : SysOperLogServiceImplFacility.summarySheet(index);
                writer.write(List.of(SysOperLogConverter.sysOperLogToSysOperLogExportPojo(entry)), sheet);
                String id = entry.getId();
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "请求地址", entry.getOperUrl());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "请求参数", entry.getOperParam());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "请求头", entry.getRequestHeaders());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "请求体", entry.getRequestBody());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "响应头", entry.getResponseHeaders());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "响应体", entry.getJsonResult());
                SysOperLogServiceImplFacility.writeParts(writer, detailRows, id, "错误消息", entry.getErrorMsg());
            });
        }
    }

    /**
     * 批量插入操作日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysOperLog> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除操作日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的操作日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新操作日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysOperLog> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增操作日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的操作日志列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysOperLog> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入操作日志，遇到重复键时更新已存在的记录。本方法不写入请求、响应及异常等长文本。
     *
     * @param record 待写入的操作日志
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysOperLog record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入操作日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的操作日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysOperLog record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 插入包含请求、响应及异常等长文本的操作日志，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的操作日志
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOrUpdateWithBLOBs(SysOperLog record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }
}
