package com.ruoyi.web.controller.business;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDeptConverter;
import com.ruoyi.common.core.domain.dto.SysDeptCreateDto;
import com.ruoyi.common.core.domain.dto.SysDeptEditDto;
import com.ruoyi.common.core.domain.dto.SysDeptListDto;
import com.ruoyi.common.core.domain.dto.SysDeptSortDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.vo.SysDeptDetailVo;
import com.ruoyi.common.core.domain.vo.SysDeptListVo;
import com.ruoyi.common.core.domain.vo.SysDeptParentVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysDeptService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dept")
public class SysDeptController extends BaseController {
    @Autowired
    private ISysDeptService deptService;

    /**
     * 获取部门列表
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @GetMapping("/list")
    public R<List<SysDeptListVo>> list(SysDeptListDto sysDeptListDto) {
        SysDept dept = SysDeptConverter.sysDeptListDtoToSysDept(sysDeptListDto);
        return R.ok(deptService.selectDeptList(dept).stream()
                .map(SysDeptConverter::sysDeptToSysDeptListVo).toList());
    }

    /**
     * 查询部门列表（排除节点）
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @GetMapping("/list/exclude/{deptId}")
    public R<List<SysDeptParentVo>> excludeChild(@PathVariable String deptId) {
        return R.ok(deptService.parentOptions(deptId));
    }

    /**
     * 根据部门编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:dept:query')")
    @GetMapping(value = "/{deptId}")
    public R<SysDeptDetailVo> getInfo(@PathVariable String deptId) {
        return R.ok(deptService.detail(deptId));
    }

    /**
     * 新增部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:add')")
    @Log(title = "部门管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysDeptCreateDto sysDeptCreateDto) {
        return toResult(deptService.insertDept(SysDeptConverter.sysDeptCreateDtoToSysDept(sysDeptCreateDto)));
    }

    /**
     * 修改部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @Log(title = "部门管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysDeptEditDto sysDeptEditDto) {
        return toResult(deptService.updateDept(SysDeptConverter.sysDeptEditDtoToSysDept(sysDeptEditDto)));
    }

    /**
     * 保存部门排序
     */
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @Log(title = "保存部门排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public R<Void> updateSort(@Valid @RequestBody SysDeptSortDto sysDeptSortDto) {
        deptService.updateDeptSort(StrUtil.splitToArray(sysDeptSortDto.getDeptIds(), ','),
                StrUtil.splitToArray(sysDeptSortDto.getOrderNums(), ','));
        return R.ok();
    }

    /**
     * 删除部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:remove')")
    @Log(title = "部门管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{deptId}")
    public R<Void> remove(@PathVariable String deptId) {
        return toResult(deptService.deleteDeptById(deptId));
    }
}
