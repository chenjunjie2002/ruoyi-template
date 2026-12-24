package com.ruoyi.generator.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.GenTableColumnConverter;
import com.ruoyi.common.core.domain.converter.GenTableConverter;
import com.ruoyi.common.core.domain.dto.GenBatchDownloadDto;
import com.ruoyi.common.core.domain.dto.GenDatabaseTableListDto;
import com.ruoyi.common.core.domain.dto.GenImportDto;
import com.ruoyi.common.core.domain.dto.GenTableEditDto;
import com.ruoyi.common.core.domain.dto.GenTableListDto;
import com.ruoyi.common.core.domain.entity.GenTable;
import com.ruoyi.common.core.domain.vo.GenDatabaseTableListVo;
import com.ruoyi.common.core.domain.vo.GenPreviewVo;
import com.ruoyi.common.core.domain.vo.GenTableColumnListVo;
import com.ruoyi.common.core.domain.vo.GenTableDetailVo;
import com.ruoyi.common.core.domain.vo.GenTableListVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.generator.service.IGenTableColumnService;
import com.ruoyi.generator.service.IGenTableService;
import com.ruoyi.generator.util.GenUtils;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * 代码生成 操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/tool/gen")
public class GenController extends BaseController {
    @Autowired
    private IGenTableService genTableService;

    @Autowired
    private IGenTableColumnService genTableColumnService;

    /**
     * 查询代码生成列表
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping("/list")
    public TableDataInfo<GenTableListVo> genList(GenTableListDto genTableListDto) {
        GenTable genTable = GenTableConverter.genTableListDtoToGenTable(genTableListDto);
        startPage();
        return getDataTable(genTableService.selectGenTableList(genTable), GenTableConverter::genTableToGenTableListVo);
    }

    /**
     * 获取代码生成信息
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:query')")
    @GetMapping(value = "/{tableId}")
    public R<GenTableDetailVo> getInfo(@PathVariable Long tableId) {
        return R.ok(genTableService.detail(tableId));
    }

    /**
     * 查询数据库列表
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping("/db/list")
    public TableDataInfo<GenDatabaseTableListVo> dataList(GenDatabaseTableListDto genDatabaseTableListDto) {
        GenTable genTable = GenTableConverter.genDatabaseTableListDtoToGenTable(genDatabaseTableListDto);
        startPage();
        return getDataTable(genTableService.selectDbTableList(genTable), GenTableConverter::genTableToGenDatabaseTableListVo);
    }

    /**
     * 查询数据表字段列表
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping(value = "/column/{tableId}")
    public TableDataInfo<GenTableColumnListVo> columnList(@PathVariable Long tableId) {
        return getDataTable(genTableColumnService.selectGenTableColumnListByTableId(tableId),
                GenTableColumnConverter::genTableColumnToGenTableColumnListVo);
    }

    /**
     * 导入表结构（保存）
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:import')")
    @Log(title = "代码生成", businessType = BusinessType.IMPORT)
    @PostMapping("/importTable")
    public R<Void> importTableSave(@Valid GenImportDto genImportDto) {
        genTableService.importTables(genImportDto);
        return R.ok();
    }

    /**
     * 修改保存代码生成业务
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:edit')")
    @Log(title = "代码生成", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> editSave(@Valid @RequestBody GenTableEditDto genTableEditDto) {
        genTableService.updateGenTable(GenTableConverter.genTableEditDtoToGenTable(genTableEditDto));
        return R.ok();
    }

    /**
     * 删除代码生成
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:remove')")
    @Log(title = "代码生成", businessType = BusinessType.DELETE)
    @DeleteMapping("/{tableIds}")
    public R<Void> remove(@PathVariable Long[] tableIds) {
        genTableService.deleteGenTableByIds(tableIds);
        return R.ok();
    }

    /**
     * 预览代码
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:preview')")
    @GetMapping("/preview/{tableId}")
    public R<List<GenPreviewVo>> preview(@PathVariable("tableId") Long tableId) throws IOException {
        return R.ok(genTableService.previewCode(tableId));
    }

    /**
     * 生成代码（下载方式）
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/download/{tableName}")
    public void download(HttpServletResponse response, @PathVariable("tableName") String tableName) throws IOException {
        GenUtils.downloadZip(response, genTableService.downloadCode(tableName));
    }

    /**
     * 生成代码（自定义路径）
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/genCode/{tableName}")
    public R<Void> genCode(@PathVariable("tableName") String tableName) {
        genTableService.generatorCode(tableName);
        return R.ok();
    }

    /**
     * 同步数据库
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:edit')")
    @Log(title = "代码生成", businessType = BusinessType.UPDATE)
    @GetMapping("/synchDb/{tableName}")
    public R<Void> synchDb(@PathVariable("tableName") String tableName) {
        genTableService.synchDb(tableName);
        return R.ok();
    }

    /**
     * 批量生成代码
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/batchGenCode")
    public void batchGenCode(HttpServletResponse response, @Valid GenBatchDownloadDto genBatchDownloadDto) throws IOException {
        GenUtils.downloadZip(response, genTableService.downloadCode(Convert.toStrArray(genBatchDownloadDto.getTables())));
    }
}
