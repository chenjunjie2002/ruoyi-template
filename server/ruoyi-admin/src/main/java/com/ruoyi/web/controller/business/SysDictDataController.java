package com.ruoyi.web.controller.business;

import cn.hutool.core.collection.CollUtil;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDictDataConverter;
import com.ruoyi.common.core.domain.dto.SysDictDataCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictDataEditDto;
import com.ruoyi.common.core.domain.dto.SysDictDataExportDto;
import com.ruoyi.common.core.domain.dto.SysDictDataListDto;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.vo.SysDictDataDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictDataListVo;
import com.ruoyi.common.core.domain.vo.SysDictDataOptionVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.service.ISysDictDataService;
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
@RequestMapping("/system/dict/data")
public class SysDictDataController extends BaseController {
    @Autowired
    private ISysDictDataService dictDataService;

    @Autowired
    private ISysDictTypeService dictTypeService;

    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @GetMapping("/list")
    public TableDataInfo<SysDictDataListVo> list(SysDictDataListDto sysDictDataListDto) {
        SysDictData dictData = SysDictDataConverter.sysDictDataListDtoToSysDictData(sysDictDataListDto);
        startPage();
        return getDataTable(dictDataService.selectDictDataList(dictData), SysDictDataConverter::sysDictDataToSysDictDataListVo);
    }

    @Log(title = "字典数据", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:dict:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysDictDataExportDto sysDictDataExportDto) {
        SysDictData dictData = SysDictDataConverter.sysDictDataExportDtoToSysDictData(sysDictDataExportDto);
        List<SysDictData> list = dictDataService.selectDictDataList(dictData);
        ExcelUtil<SysDictData> util = new ExcelUtil<SysDictData>(SysDictData.class);
        util.exportExcel(response, list, "字典数据");
    }

    /**
     * 查询字典数据详细
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @GetMapping(value = "/{dictCode}")
    public R<SysDictDataDetailVo> getInfo(@PathVariable String dictCode) {
        return R.ok(SysDictDataConverter.sysDictDataToSysDictDataDetailVo(dictDataService.selectDictDataById(dictCode)));
    }

    /**
     * 根据字典类型查询字典数据信息
     */
    @GetMapping(value = "/type/{dictType}")
    public R<List<SysDictDataOptionVo>> dictType(@PathVariable String dictType) {
        return R.ok(CollUtil.emptyIfNull(dictTypeService.selectDictDataByType(dictType)).stream()
                .map(SysDictDataConverter::sysDictDataToSysDictDataOptionVo).toList());
    }

    /**
     * 新增字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典数据", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysDictDataCreateDto sysDictDataCreateDto) {
        return toResult(dictDataService.insertDictData(SysDictDataConverter.sysDictDataCreateDtoToSysDictData(sysDictDataCreateDto)));
    }

    /**
     * 修改保存字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典数据", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysDictDataEditDto sysDictDataEditDto) {
        return toResult(dictDataService.updateDictData(SysDictDataConverter.sysDictDataEditDtoToSysDictData(sysDictDataEditDto)));
    }

    /**
     * 删除字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.DELETE)
    @DeleteMapping("/{dictCodes}")
    public R<Void> remove(@PathVariable String[] dictCodes) {
        dictDataService.deleteDictDataByIds(dictCodes);
        return R.ok();
    }
}
