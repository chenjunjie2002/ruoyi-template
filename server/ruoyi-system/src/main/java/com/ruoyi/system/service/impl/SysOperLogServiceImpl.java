package com.ruoyi.system.service.impl;

import jakarta.servlet.http.HttpServletResponse;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import java.io.IOException;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import java.util.ArrayList;
import com.ruoyi.common.utils.poi.ExcelUtil;
import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.system.mapper.SysOperLogMapper;
import com.ruoyi.system.service.ISysOperLogService;
import com.ruoyi.system.service.impl.facility.SysOperLogServiceImplFacility;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 操作日志 服务层处理
 *
 * @author ruoyi
 */
@Service
@Log4j2
public class SysOperLogServiceImpl extends ServiceImpl<SysOperLogMapper, SysOperLog> implements ISysOperLogService {
    @Autowired
    private SysOperLogMapper operLogMapper;

    /**
     * 新增操作日志
     *
     * @param operLog 操作日志对象
     */
    @Override
    public void insertOperlog(SysOperLog operLog) {
        try {
            baseMapper.insert(operLog);
        } catch (DuplicateKeyException duplicate) {
            // 唯一键只有预分配的 oper_id。重投不得覆盖原记录，尤其不能改变清除标记。
            log.debug("忽略重复操作日志 {}", operLog.getOperId());
        }
    }

    /**
     * 查询系统操作日志集合
     *
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    @Override
    public List<SysOperLog> selectOperLogList(SysOperLog operLog) {
        return operLogMapper.selectOperLogList(operLog);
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
                .eq(SysOperLog::getClearable, true).in(SysOperLog::getOperId, (Object[]) operIds));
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
        return lambdaQuery().select(SysOperLog::getOperId, SysOperLog::getTraceId, SysOperLog::getParentOperId,
                        SysOperLog::getPreviousOperId, SysOperLog::getLogSource, SysOperLog::getTitle,
                        SysOperLog::getServiceName, SysOperLog::getMethod, SysOperLog::getStatus,
                        SysOperLog::getOperTime, SysOperLog::getCostTime, SysOperLog::getHttpStatus,
                        SysOperLog::getBusinessCode, SysOperLog::getClearable)
                .eq(SysOperLog::getTraceId, traceId)
                .orderByAsc(SysOperLog::getOperTime, SysOperLog::getOperId).list();
    }

    @Override
    public void exportOperLogs(HttpServletResponse response, SysOperLogExportDto sysOperLogExportDto) throws IOException {
        SysOperLog filter = SysOperLogConverter.sysOperLogExportDtoToSysOperLog(sysOperLogExportDto);
        try (SXSSFWorkbook workbook = new SXSSFWorkbook()) {
            workbook.setCompressTempFiles(true);
            List<SysOperLog> summaries = new ArrayList<>();
            ExcelUtil<SysOperLog> summary = new ExcelUtil<>(SysOperLog.class);
            summary.initWithWorkbook(workbook, summaries, "操作日志", null);
            baseMapper.exportOperLogs(filter, row -> {
                SysOperLog entry = row.getResultObject();
                String id = entry.getOperId();
                SysOperLogServiceImplFacility.writeParts(workbook, id, "请求地址", entry.getOperUrl());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "请求参数", entry.getOperParam());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "请求头", entry.getRequestHeaders());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "请求体", entry.getRequestBody());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "响应头", entry.getResponseHeaders());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "响应体", entry.getJsonResult());
                SysOperLogServiceImplFacility.writeParts(workbook, id, "错误消息", entry.getErrorMsg());
                entry.setOperUrl(null);
                entry.setOperParam(null);
                entry.setRequestHeaders(null);
                entry.setRequestBody(null);
                entry.setResponseHeaders(null);
                entry.setJsonResult(null);
                entry.setErrorMsg(null);
                summaries.add(entry);
            });
            summary.writeSheet();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=operlog.xlsx");
            workbook.write(response.getOutputStream());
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
