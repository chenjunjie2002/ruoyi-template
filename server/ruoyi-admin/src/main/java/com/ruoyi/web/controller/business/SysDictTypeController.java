package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDictTypeConverter;
import com.ruoyi.common.core.domain.dto.SysDictTypeCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeDetailDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeEditDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeExportDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeListDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeOptionsDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeRefreshCacheDto;
import com.ruoyi.common.core.domain.dto.SysDictTypeRemoveDto;
import com.ruoyi.common.core.domain.pojo.SysDictTypeExportPojo;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDictTypeDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeListVo;
import com.ruoyi.common.core.domain.vo.SysDictTypeOptionVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysDictTypeService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * 数据字典信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dict/type")
public class SysDictTypeController {
    @Autowired
    private ISysDictTypeService dictTypeService;

    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @PostMapping("/list")
    public PageRes<SysDictTypeListVo> list(@Valid @RequestBody SysDictTypeListDto sysDictTypeListDto) {
        SysDictTypeQueryPojo dictType = SysDictTypeConverter.sysDictTypeListDtoToSysDictTypeQueryPojo(sysDictTypeListDto);
        return PageRes.from(dictTypeService.selectDictTypeList(dictType, sysDictTypeListDto.toPage()), SysDictTypeConverter::sysDictTypeToSysDictTypeListVo);
    }

    @Log(title = "字典类型", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:dict:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysDictTypeExportDto sysDictTypeExportDto) throws IOException {
        SysDictTypeQueryPojo dictType = SysDictTypeConverter.sysDictTypeExportDtoToSysDictTypeQueryPojo(sysDictTypeExportDto);
        List<SysDictTypeExportPojo> rows = dictTypeService.selectDictTypeList(dictType).stream()
                .map(SysDictTypeConverter::sysDictTypeToSysDictTypeExportPojo).toList();
        FileUtils.writeExcel(response, "字典类型", SysDictTypeExportPojo.class, rows);
    }

    /**
     * 查询字典类型详细
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @PostMapping("/detail")
    public R<SysDictTypeDetailVo> getInfo(@Valid @RequestBody SysDictTypeDetailDto request) {
        return R.detail(SysDictTypeConverter.sysDictTypeToSysDictTypeDetailVo(dictTypeService.selectDictTypeById(request.getDictId())));
    }

    /**
     * 新增字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典类型", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDictTypeCreateDto sysDictTypeCreateDto) {
        return R.changed(dictTypeService.insertDictType(SysDictTypeConverter.sysDictTypeCreateDtoToSysDictType(sysDictTypeCreateDto)));
    }

    /**
     * 修改字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典类型", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDictTypeEditDto sysDictTypeEditDto) {
        return R.changed(dictTypeService.updateDictType(SysDictTypeConverter.sysDictTypeEditDtoToSysDictType(sysDictTypeEditDto)));
    }

    /**
     * 删除字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysDictTypeRemoveDto request) {
        dictTypeService.deleteDictTypeByIds(request.getDictIds());
        return R.ok();
    }

    /**
     * 刷新字典缓存
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.CLEAN)
    @PostMapping("/refreshCache")
    public R<Void> refreshCache(@RequestBody SysDictTypeRefreshCacheDto request) {
        dictTypeService.resetDictCache();
        return R.ok();
    }

    /**
     * 获取字典选择框列表
     */
    @PostMapping("/optionselect")
    public R<List<SysDictTypeOptionVo>> optionselect(@RequestBody SysDictTypeOptionsDto request) {
        return R.ok(dictTypeService.selectDictTypeAll().stream()
                .map(SysDictTypeConverter::sysDictTypeToSysDictTypeOptionVo).toList());
    }
}
