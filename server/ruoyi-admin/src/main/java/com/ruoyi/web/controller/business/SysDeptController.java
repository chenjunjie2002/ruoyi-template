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
 * 部门管理
 * 维护部门层级、负责人和显示顺序。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/dept")
public class SysDeptController {
    @Autowired
    private ISysDeptService deptService;

    /**
     * 查询部门列表
     * 在可见范围内筛选部门，客户端可按 parentId 组装树。需要 system:dept:list 权限。
     *
     * @param sysDeptListDto 部门筛选条件，无条件时发送空对象
     * @return 未分页的部门列表，无匹配记录时返回空数组
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @PostMapping("/list")
    public R<List<SysDeptListVo>> list(@Valid @RequestBody SysDeptListDto sysDeptListDto) {
        SysDeptQueryPojo dept = SysDeptConverter.sysDeptListDtoToSysDeptQueryPojo(sysDeptListDto);
        return R.ok(deptService.selectDeptList(dept).stream()
                .map(SysDeptConverter::sysDeptToSysDeptListVo).toList());
    }

    /**
     * 查询可选上级部门
     * 从可见部门中排除当前部门及其全部下级，供编辑时选择上级。需要 system:dept:list 权限。
     *
     * @param request 当前部门编号
     * @return 可作为上级的部门列表
     */
    @PreAuthorize("@ss.hasPermi('system:dept:list')")
    @PostMapping("/list/exclude")
    public R<List<SysDeptParentVo>> excludeChild(@Valid @RequestBody SysDeptExcludeChildDto request) {
        return R.ok(deptService.parentOptions(request.getDeptId()));
    }

    /**
     * 获取部门详情
     * 校验数据范围后读取部门资料。需要 system:dept:query 权限。
     *
     * @param request 部门编号
     * @return 部门资料及版本号
     */
    @PreAuthorize("@ss.hasPermi('system:dept:query')")
    @PostMapping("/detail")
    public R<SysDeptDetailVo> getInfo(@Valid @RequestBody SysDeptDetailDto request) {
        return R.detail(deptService.detail(request.getDeptId()));
    }

    /**
     * 新增部门
     * 在指定上级下创建部门并设置显示顺序。需要 system:dept:add 权限。
     *
     * @param sysDeptCreateDto 上级编号、部门名称、显示顺序及联系信息
     * @return 部门创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:dept:add')")
    @Log(title = "部门管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysDeptCreateDto sysDeptCreateDto) {
        return R.changed(deptService.insertDept(SysDeptConverter.sysDeptCreateDtoToSysDept(sysDeptCreateDto)));
    }

    /**
     * 修改部门
     * 按版本更新部门资料，调整上级时同步维护下级部门的祖级路径。需要 system:dept:edit 权限。
     *
     * @param sysDeptEditDto 部门编号、版本号和部门资料
     * @return 部门修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:dept:edit')")
    @Log(title = "部门管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysDeptEditDto sysDeptEditDto) {
        return R.changed(deptService.updateDept(SysDeptConverter.sysDeptEditDtoToSysDept(sysDeptEditDto)));
    }

    /**
     * 批量调整部门顺序
     * 部门编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。需要 system:dept:edit 权限。
     *
     * @param sysDeptSortDto 等长的部门编号、显示顺序和版本号数组
     * @return 排序保存结果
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
     * 存在下级部门、关联用户或角色数据权限时无法删除。需要 system:dept:remove 权限。
     *
     * @param request 待删除的部门编号
     * @return 部门删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:dept:remove')")
    @Log(title = "部门管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysDeptRemoveDto request) {
        return R.changed(deptService.deleteDeptById(request.getDeptId()));
    }
}
