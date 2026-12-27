package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDeptConverter;
import com.ruoyi.common.core.domain.dto.SysDeptCreateDto;
import com.ruoyi.common.core.domain.dto.SysDeptDetailDto;
import com.ruoyi.common.core.domain.dto.SysDeptEditDto;
import com.ruoyi.common.core.domain.dto.SysDeptExcludeChildDto;
import com.ruoyi.common.core.domain.dto.SysDeptListDto;
import com.ruoyi.common.core.domain.dto.SysDeptRemoveDto;
import com.ruoyi.common.core.domain.dto.SysDeptSortDto;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.vo.SysDeptDetailVo;
import com.ruoyi.common.core.domain.vo.SysDeptListVo;
import com.ruoyi.common.core.domain.vo.SysDeptParentVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysDeptService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 部门信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dept")
public class SysDeptController {
    @Autowired
    private ISysDeptService deptService;

    /**
     * 获取部门列表
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @PostMapping("/list")
    public R<List<SysDeptListVo>> list(@Valid @RequestBody SysDeptListDto sysDeptListDto) {
        SysDeptQueryPojo dept = SysDeptConverter.sysDeptListDtoToSysDeptQueryPojo(sysDeptListDto);
        return R.ok(deptService.selectDeptList(dept).stream()
                .map(SysDeptConverter::sysDeptToSysDeptListVo).toList());
    }

    /**
     * 查询部门列表（排除节点）
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @PostMapping("/list/exclude")
    public R<List<SysDeptParentVo>> excludeChild(@Valid @RequestBody SysDeptExcludeChildDto request) {
        return R.ok(deptService.parentOptions(request.getDeptId()));
    }

    /**
     * 根据部门编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:dept:query')")
    @PostMapping("/detail")
    public R<SysDeptDetailVo> getInfo(@Valid @RequestBody SysDeptDetailDto request) {
        return R.detail(deptService.detail(request.getDeptId()));
    }

    /**
     * 新增部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:add')")
    @Log(title = "部门管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDeptCreateDto sysDeptCreateDto) {
        return R.changed(deptService.insertDept(SysDeptConverter.sysDeptCreateDtoToSysDept(sysDeptCreateDto)));
    }

    /**
     * 修改部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @Log(title = "部门管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDeptEditDto sysDeptEditDto) {
        return R.changed(deptService.updateDept(SysDeptConverter.sysDeptEditDtoToSysDept(sysDeptEditDto)));
    }

    /**
     * 保存部门排序
     */
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @Log(title = "保存部门排序", businessType = BusinessType.UPDATE)
    @PostMapping("/updateSort")
    public R<Void> updateSort(@Valid @RequestBody SysDeptSortDto sysDeptSortDto) {
        deptService.updateDeptSort(sysDeptSortDto.getDeptIds(), sysDeptSortDto.getOrderNums(), sysDeptSortDto.getVersions());
        return R.ok();
    }

    /**
     * 删除部门
     */
    @PreAuthorize("@ss.hasPermi('system:dept:remove')")
    @Log(title = "部门管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysDeptRemoveDto request) {
        return R.changed(deptService.deleteDeptById(request.getDeptId()));
    }
}
