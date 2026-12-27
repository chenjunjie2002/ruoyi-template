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
 * 字典数据
 * 维护各字典类型下的标签、键值、样式和排序。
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

    /**
     * 分页查询字典数据
     * 按所属类型、标签、状态等筛选字典项。需要 system:dict:list 权限。
     *
     * @param sysDictDataListDto 字典数据筛选条件和分页参数
     * @return 字典数据列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:dict:list')")
    @PostMapping("/list")
    public PageRes<SysDictDataListVo> list(@Valid @RequestBody SysDictDataListDto sysDictDataListDto) {
        SysDictDataQueryPojo dictData = SysDictDataConverter.sysDictDataListDtoToSysDictDataQueryPojo(sysDictDataListDto);
        return PageRes.from(dictDataService.selectDictDataList(dictData, sysDictDataListDto.toPage()), SysDictDataConverter::sysDictDataToSysDictDataListVo);
    }

    /**
     * 导出字典数据
     * 沿用字典数据列表的筛选条件，导出全部匹配记录。需要 system:dict:export 权限。
     *
     * @param response 输出字典数据 Excel 文件
     * @param sysDictDataExportDto 字典数据筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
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
     * 获取字典数据详情
     * 使用字典项编号查询单条记录。需要 system:dict:query 权限。
     *
     * @param request 字典项编号
     * @return 字典项配置及版本号
     */
    @PreAuthorize("@ss.hasPermi('system:dict:query')")
    @PostMapping("/detail")
    public R<SysDictDataDetailVo> getInfo(@Valid @RequestBody SysDictDataDetailDto request) {
        return R.detail(SysDictDataConverter.sysDictDataToSysDictDataDetailVo(dictDataService.selectDictDataById(request.getDictCode())));
    }

    /**
     * 按类型获取字典选项
     * 按类型标识读取正常状态的字典项，供表单选择和列表显示。需要登录。
     *
     * @param request 字典类型标识
     * @return 字典选项列表，无可用项时为空列表
     */
    @PostMapping("/type")
    public R<List<SysDictDataOptionVo>> dictType(@Valid @RequestBody SysDictDataOptionsDto request) {
        return R.ok(CollUtil.emptyIfNull(dictTypeService.selectDictDataByType(request.getDictType())).stream()
                .map(SysDictDataConverter::sysDictDataToSysDictDataOptionVo).toList());
    }

    /**
     * 新增字典数据
     * 在指定类型下添加字典项并更新相应缓存。需要 system:dict:add 权限。
     *
     * @param sysDictDataCreateDto 所属类型、标签、键值、排序和样式配置
     * @return 字典项创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:add')")
    @Log(title = "字典数据", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDictDataCreateDto sysDictDataCreateDto) {
        return R.changed(dictDataService.insertDictData(SysDictDataConverter.sysDictDataCreateDtoToSysDictData(sysDictDataCreateDto)));
    }

    /**
     * 修改字典数据
     * 按版本更新字典项，变更所属类型时同步更新相关缓存。需要 system:dict:edit 权限。
     *
     * @param sysDictDataEditDto 字典项编号、版本号及字典项配置
     * @return 字典项修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:edit')")
    @Log(title = "字典数据", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDictDataEditDto sysDictDataEditDto) {
        return R.changed(dictDataService.updateDictData(SysDictDataConverter.sysDictDataEditDtoToSysDictData(sysDictDataEditDto)));
    }

    /**
     * 删除字典数据
     * 按编号移除选中的字典项并刷新相关缓存。需要 system:dict:remove 权限。
     *
     * @param request 待删除的字典项编号列表
     * @return 字典项删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:dict:remove')")
    @Log(title = "字典类型", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysDictDataRemoveDto request) {
        dictDataService.deleteDictDataByIds(request.getDictCodes());
        return R.ok();
    }
}
