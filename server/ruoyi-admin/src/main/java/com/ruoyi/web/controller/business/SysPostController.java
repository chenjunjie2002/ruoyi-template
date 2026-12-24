package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysPostConverter;
import com.ruoyi.common.core.domain.dto.SysPostCreateDto;
import com.ruoyi.common.core.domain.dto.SysPostEditDto;
import com.ruoyi.common.core.domain.dto.SysPostExportDto;
import com.ruoyi.common.core.domain.dto.SysPostListDto;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.vo.SysPostDetailVo;
import com.ruoyi.common.core.domain.vo.SysPostListVo;
import com.ruoyi.common.core.domain.vo.SysPostOptionVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.service.ISysPostService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 岗位信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/post")
public class SysPostController extends BaseController {
    @Autowired
    private ISysPostService postService;

    /**
     * 获取岗位列表
     */
    @PreAuthorize("@ss.hasPermi('system:post:list')")
    @GetMapping("/list")
    public TableDataInfo<SysPostListVo> list(SysPostListDto sysPostListDto) {
        SysPost post = SysPostConverter.sysPostListDtoToSysPost(sysPostListDto);
        startPage();
        return getDataTable(postService.selectPostList(post), SysPostConverter::sysPostToSysPostListVo);
    }

    @Log(title = "岗位管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:post:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysPostExportDto sysPostExportDto) {
        SysPost post = SysPostConverter.sysPostExportDtoToSysPost(sysPostExportDto);
        List<SysPost> list = postService.selectPostList(post);
        ExcelUtil<SysPost> util = new ExcelUtil<SysPost>(SysPost.class);
        util.exportExcel(response, list, "岗位数据");
    }

    /**
     * 根据岗位编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:post:query')")
    @GetMapping(value = "/{postId}")
    public R<SysPostDetailVo> getInfo(@PathVariable String postId) {
        return R.ok(SysPostConverter.sysPostToSysPostDetailVo(postService.selectPostById(postId)));
    }

    /**
     * 新增岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:add')")
    @Log(title = "岗位管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysPostCreateDto sysPostCreateDto) {
        return toResult(postService.insertPost(SysPostConverter.sysPostCreateDtoToSysPost(sysPostCreateDto)));
    }

    /**
     * 修改岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:edit')")
    @Log(title = "岗位管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysPostEditDto sysPostEditDto) {
        return toResult(postService.updatePost(SysPostConverter.sysPostEditDtoToSysPost(sysPostEditDto)));
    }

    /**
     * 删除岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:remove')")
    @Log(title = "岗位管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{postIds}")
    public R<Void> remove(@PathVariable String[] postIds) {
        return toResult(postService.deletePostByIds(postIds));
    }

    /**
     * 获取岗位选择框列表
     */
    @GetMapping("/optionselect")
    public R<List<SysPostOptionVo>> optionselect() {
        return R.ok(postService.selectPostAll().stream()
                .map(SysPostConverter::sysPostToSysPostOptionVo).toList());
    }
}
