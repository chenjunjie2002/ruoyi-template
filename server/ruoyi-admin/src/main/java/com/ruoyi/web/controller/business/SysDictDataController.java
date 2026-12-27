package com.ruoyi.web.controller.business;

import cn.hutool.core.collection.CollUtil;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDictDataConverter;
import com.ruoyi.common.core.domain.dto.SysDictDataCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictDataDetailDto;
import com.ruoyi.common.core.domain.dto.SysDictDataEditDto;
import com.ruoyi.common.core.domain.dto.SysDictDataExportDto;
import com.ruoyi.common.core.domain.dto.SysDictDataListDto;
import com.ruoyi.common.core.domain.dto.SysDictDataOptionsDto;
import com.ruoyi.common.core.domain.dto.SysDictDataRemoveDto;
import com.ruoyi.common.core.domain.pojo.SysDictDataExportPojo;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDictDataDetailVo;
import com.ruoyi.common.core.domain.vo.SysDictDataListVo;
import com.ruoyi.common.core.domain.vo.SysDictDataOptionVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysDictDataService;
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
@RequestMapping("/system/dict/data")
public class SysDictDataController {
    @Autowired
    private ISysDictDataService dictDataService;

    @Autowired
    private ISysDictTypeService dictTypeService;

    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @PostMapping("/list")
    public PageRes<SysDictDataListVo> list(@Valid @RequestBody SysDictDataListDto sysDictDataListDto) {
        SysDictDataQueryPojo dictData = SysDictDataConverter.sysDictDataListDtoToSysDictDataQueryPojo(sysDictDataListDto);
        return PageRes.from(dictDataService.selectDictDataList(dictData, sysDictDataListDto.toPage()), SysDictDataConverter::sysDictDataToSysDictDataListVo);
    }

    @Log(title = "字典数据", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:dict:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysDictDataExportDto sysDictDataExportDto) throws IOException {
        SysDictDataQueryPojo dictData = SysDictDataConverter.sysDictDataExportDtoToSysDictDataQueryPojo(sysDictDataExportDto);
        List<SysDictDataExportPojo> rows = dictDataService.selectDictDataList(dictData).stream()
                .map(SysDictDataConverter::sysDictDataToSysDictDataExportPojo).toList();
        FileUtils.writeExcel(response, "字典数据", SysDictDataExportPojo.class, rows);
    }

    /**
     * 查询字典数据详细
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @PostMapping("/detail")
    public R<SysDictDataDetailVo> getInfo(@Valid @RequestBody SysDictDataDetailDto request) {
        return R.detail(SysDictDataConverter.sysDictDataToSysDictDataDetailVo(dictDataService.selectDictDataById(request.getDictCode())));
    }

    /**
     * 根据字典类型查询字典数据信息
     */
    @PostMapping("/type")
    public R<List<SysDictDataOptionVo>> dictType(@Valid @RequestBody SysDictDataOptionsDto request) {
        return R.ok(CollUtil.emptyIfNull(dictTypeService.selectDictDataByType(request.getDictType())).stream()
                .map(SysDictDataConverter::sysDictDataToSysDictDataOptionVo).toList());
    }

    /**
     * 新增字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典数据", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDictDataCreateDto sysDictDataCreateDto) {
        return R.changed(dictDataService.insertDictData(SysDictDataConverter.sysDictDataCreateDtoToSysDictData(sysDictDataCreateDto)));
    }

    /**
     * 修改保存字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典数据", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDictDataEditDto sysDictDataEditDto) {
        return R.changed(dictDataService.updateDictData(SysDictDataConverter.sysDictDataEditDtoToSysDictData(sysDictDataEditDto)));
    }

    /**
     * 删除字典类型
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysDictDataRemoveDto request) {
        dictDataService.deleteDictDataByIds(request.getDictCodes());
        return R.ok();
    }
}
