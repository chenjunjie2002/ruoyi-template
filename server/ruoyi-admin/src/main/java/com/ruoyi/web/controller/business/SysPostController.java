package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysPostConverter;
import com.ruoyi.common.core.domain.dto.SysPostCreateDto;
import com.ruoyi.common.core.domain.dto.SysPostDetailDto;
import com.ruoyi.common.core.domain.dto.SysPostEditDto;
import com.ruoyi.common.core.domain.dto.SysPostExportDto;
import com.ruoyi.common.core.domain.dto.SysPostListDto;
import com.ruoyi.common.core.domain.dto.SysPostOptionsDto;
import com.ruoyi.common.core.domain.dto.SysPostRemoveDto;
import com.ruoyi.common.core.domain.pojo.SysPostExportPojo;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import com.ruoyi.common.core.domain.vo.SysPostDetailVo;
import com.ruoyi.common.core.domain.vo.SysPostListVo;
import com.ruoyi.common.core.domain.vo.SysPostOptionVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysPostService;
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
 * 岗位信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/post")
public class SysPostController {
    @Autowired
    private ISysPostService postService;

    /**
     * 获取岗位列表
     */
    @PreAuthorize("@ss.hasPermi('system:post:list')")
    @PostMapping("/list")
    public PageRes<SysPostListVo> list(@Valid @RequestBody SysPostListDto sysPostListDto) {
        SysPostQueryPojo post = SysPostConverter.sysPostListDtoToSysPostQueryPojo(sysPostListDto);
        return PageRes.from(postService.selectPostList(post, sysPostListDto.toPage()), SysPostConverter::sysPostToSysPostListVo);
    }

    @Log(title = "岗位管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:post:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysPostExportDto sysPostExportDto) throws IOException {
        SysPostQueryPojo post = SysPostConverter.sysPostExportDtoToSysPostQueryPojo(sysPostExportDto);
        List<SysPostExportPojo> rows = postService.selectPostList(post).stream()
                .map(SysPostConverter::sysPostToSysPostExportPojo).toList();
        FileUtils.writeExcel(response, "岗位数据", SysPostExportPojo.class, rows);
    }

    /**
     * 根据岗位编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:post:query')")
    @PostMapping("/detail")
    public R<SysPostDetailVo> getInfo(@Valid @RequestBody SysPostDetailDto request) {
        return R.detail(SysPostConverter.sysPostToSysPostDetailVo(postService.selectPostById(request.getPostId())));
    }

    /**
     * 新增岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:add')")
    @Log(title = "岗位管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysPostCreateDto sysPostCreateDto) {
        return R.changed(postService.insertPost(SysPostConverter.sysPostCreateDtoToSysPost(sysPostCreateDto)));
    }

    /**
     * 修改岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:edit')")
    @Log(title = "岗位管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysPostEditDto sysPostEditDto) {
        return R.changed(postService.updatePost(SysPostConverter.sysPostEditDtoToSysPost(sysPostEditDto)));
    }

    /**
     * 删除岗位
     */
    @PreAuthorize("@ss.hasPermi('system:post:remove')")
    @Log(title = "岗位管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysPostRemoveDto request) {
        return R.changed(postService.deletePostByIds(request.getPostIds()));
    }

    /**
     * 获取岗位选择框列表
     */
    @PostMapping("/optionselect")
    public R<List<SysPostOptionVo>> optionselect(@RequestBody SysPostOptionsDto request) {
        return R.ok(postService.selectPostAll().stream()
                .map(SysPostConverter::sysPostToSysPostOptionVo).toList());
    }
}
