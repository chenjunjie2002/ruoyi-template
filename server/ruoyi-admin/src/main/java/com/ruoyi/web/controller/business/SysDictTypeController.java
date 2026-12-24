package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDictTypeConverter;
import com.ruoyi.common.core.domain.dto.SysDictTypeCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeEditDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeExportDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeListDto;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.vo.SysDictTypeDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeListVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeOptionVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.service.ISysDictTypeService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据字典信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dict/type")
public class SysDictTypeController extends BaseController {
    @Autowired
    private ISysDictTypeService dictTypeService;

    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @GetMapping("/list")
    public TableDataInfo<SysDictTypeListVo> list(SysDictTypeListDto sysDictTypeListDto) {
        SysDictType dictType = SysDictTypeConverter.sysDictTypeListDtoToSysDictType(sysDictTypeListDto);
        startPage();
        return getDataTable(dictTypeService.selectDictTypeList(dictType), SysDictTypeConverter::sysDictTypeToSysDictTypeListVo);
    }

    @Log(title = "字典类型", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:dict:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysDictTypeExportDto sysDictTypeExportDto) {
        SysDictType dictType = SysDictTypeConverter.sysDictTypeExportDtoToSysDictType(sysDictTypeExportDto);
        List<SysDictType> list = dictTypeService.selectDictTypeList(dictType);
        ExcelUtil<SysDictType> util = new ExcelUtil<SysDictType>(SysDictType.class);
        util.exportExcel(response, list, "字典类型");
    }

    /**
     * 查询字典类型详细
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @GetMapping(value = "/{dictId}")
    public R<SysDictTypeDetailVo> getInfo(@PathVariable String dictId) {
        return R.ok(SysDictTypeConverter.sysDictTypeToSysDictTypeDetailVo(dictTypeService.selectDictTypeById(dictId)));
    }

    /**
     * 新增字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典类型", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysDictTypeCreateDto sysDictTypeCreateDto) {
        return toResult(dictTypeService.insertDictType(SysDictTypeConverter.sysDictTypeCreateDtoToSysDictType(sysDictTypeCreateDto)));
    }

    /**
     * 修改字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典类型", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysDictTypeEditDto sysDictTypeEditDto) {
        return toResult(dictTypeService.updateDictType(SysDictTypeConverter.sysDictTypeEditDtoToSysDictType(sysDictTypeEditDto)));
    }

    /**
     * 删除字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.DELETE)
    @DeleteMapping("/{dictIds}")
    public R<Void> remove(@PathVariable String[] dictIds) {
        dictTypeService.deleteDictTypeByIds(dictIds);
        return R.ok();
    }

    /**
     * 刷新字典缓存
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.CLEAN)
    @DeleteMapping("/refreshCache")
    public R<Void> refreshCache() {
        dictTypeService.resetDictCache();
        return R.ok();
    }

    /**
     * 获取字典选择框列表
     */
    @GetMapping("/optionselect")
    public R<List<SysDictTypeOptionVo>> optionselect() {
        return R.ok(dictTypeService.selectDictTypeAll().stream()
                .map(SysDictTypeConverter::sysDictTypeToSysDictTypeOptionVo).toList());
    }
}
