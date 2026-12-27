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
 * 字典类型
 * 维护字典分类、类型标识和字典缓存。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dict/type")
public class SysDictTypeController {
    @Autowired
    private ISysDictTypeService dictTypeService;

    /**
     * 分页查询字典类型
     * 按字典名称、类型标识、状态和创建时间等条件筛选。需要 system:dict:list 权限。
     *
     * @param sysDictTypeListDto 字典类型筛选条件和分页参数
     * @return 字典类型列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @PostMapping("/list")
    public PageRes<SysDictTypeListVo> list(@Valid @RequestBody SysDictTypeListDto sysDictTypeListDto) {
        SysDictTypeQueryPojo dictType = SysDictTypeConverter.sysDictTypeListDtoToSysDictTypeQueryPojo(sysDictTypeListDto);
        return PageRes.from(dictTypeService.selectDictTypeList(dictType, sysDictTypeListDto.toPage()), SysDictTypeConverter::sysDictTypeToSysDictTypeListVo);
    }

    /**
     * 导出字典类型
     * 沿用类型列表的筛选条件，导出全部匹配记录。需要 system:dict:export 权限。
     *
     * @param response 输出字典类型 Excel 文件
     * @param sysDictTypeExportDto 字典类型筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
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
     * 获取字典类型详情
     * 使用类型编号读取字典的名称、标识和状态。需要 system:dict:query 权限。
     *
     * @param request 字典类型编号
     * @return 字典类型配置及版本号
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @PostMapping("/detail")
    public R<SysDictTypeDetailVo> getInfo(@Valid @RequestBody SysDictTypeDetailDto request) {
        return R.detail(SysDictTypeConverter.sysDictTypeToSysDictTypeDetailVo(dictTypeService.selectDictTypeById(request.getDictId())));
    }

    /**
     * 新增字典类型
     * 类型标识必须唯一，供字典数据和下拉选项查询使用。需要 system:dict:add 权限。
     *
     * @param sysDictTypeCreateDto 字典名称、类型标识和状态
     * @return 字典类型创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典类型", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDictTypeCreateDto sysDictTypeCreateDto) {
        return R.changed(dictTypeService.insertDictType(SysDictTypeConverter.sysDictTypeCreateDtoToSysDictType(sysDictTypeCreateDto)));
    }

    /**
     * 修改字典类型
     * 按版本更新类型配置，更换类型标识后保留原有字典数据关联。需要 system:dict:edit 权限。
     *
     * @param sysDictTypeEditDto 字典类型编号、版本号及类型配置
     * @return 字典类型修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典类型", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDictTypeEditDto sysDictTypeEditDto) {
        return R.changed(dictTypeService.updateDictType(SysDictTypeConverter.sysDictTypeEditDtoToSysDictType(sysDictTypeEditDto)));
    }

    /**
     * 删除字典类型
     * 如类型下仍有字典数据，须先移除或迁移这些数据。需要 system:dict:remove 权限。
     *
     * @param request 待删除的字典类型编号列表
     * @return 字典类型删除结果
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
     * 清除原有字典缓存，按类型重新加载正常状态的字典数据。需要 system:dict:remove 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 字典缓存刷新结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.CLEAN)
    @PostMapping("/refreshCache")
    public R<Void> refreshCache(@RequestBody SysDictTypeRefreshCacheDto request) {
        dictTypeService.resetDictCache();
        return R.ok();
    }

    /**
     * 获取字典类型选项
     * 按编号顺序返回全部类型，选项中包含状态。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 未分页的字典类型选项列表
     */
    @PostMapping("/optionselect")
    public R<List<SysDictTypeOptionVo>> optionselect(@RequestBody SysDictTypeOptionsDto request) {
        return R.ok(dictTypeService.selectDictTypeAll().stream()
                .map(SysDictTypeConverter::sysDictTypeToSysDictTypeOptionVo).toList());
    }
}
