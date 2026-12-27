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
 * 操作日志 服务层处理
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class SysOperLogServiceImpl extends ServiceImpl<SysOperLogMapper, SysOperLog> implements ISysOperLogService {
    /**
     * 新增操作日志
     *
     * @param operLog 操作日志对象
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
     * 查询系统操作日志集合
     *
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    @Override
    public List<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog) {
        return baseMapper.selectOperLogList(operLog, null);
    }

    @Override
    public IPage<SysOperLog> selectOperLogList(SysOperLogQueryPojo operLog, IPage<SysOperLog> page) {
        return page.setRecords(baseMapper.selectOperLogList(operLog, page));
    }

    /**
     * 批量删除系统操作日志
     *
     * @param operIds 需要删除的操作日志ID
     * @return 结果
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
     * 查询操作日志详细
     *
     * @param operId 操作ID
     * @return 操作日志对象
     */
    @Override
    public SysOperLog selectOperLogById(String operId) {
        return SysOperLogServiceImplFacility.requireRecord(getById(operId));
    }

    /**
     * 清空操作日志
     */
    @Override
    public int cleanOperLog() {
        return baseMapper.delete(Wrappers.<SysOperLog>lambdaQuery().eq(SysOperLog::getClearable, true));
    }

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

    @Override
    public int batchInsertOrUpdate(List<SysOperLog> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysOperLog> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysOperLog> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysOperLog record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysOperLog record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public int insertOrUpdateWithBLOBs(SysOperLog record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }
}
