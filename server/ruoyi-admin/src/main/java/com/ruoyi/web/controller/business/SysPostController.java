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
 * 岗位管理
 * 维护岗位编码、名称、状态和显示顺序。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/post")
public class SysPostController {
    @Autowired
    private ISysPostService postService;

    /**
     * 分页查询岗位
     * 按岗位编码、名称、状态等条件筛选。需要 system:post:list 权限。
     *
     * @param sysPostListDto 岗位筛选条件和分页参数
     * @return 岗位列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:post:list')")
    @PostMapping("/list")
    public PageRes<SysPostListVo> list(@Valid @RequestBody SysPostListDto sysPostListDto) {
        SysPostQueryPojo post = SysPostConverter.sysPostListDtoToSysPostQueryPojo(sysPostListDto);
        return PageRes.from(postService.selectPostList(post, sysPostListDto.toPage()), SysPostConverter::sysPostToSysPostListVo);
    }

    /**
     * 导出岗位
     * 沿用岗位列表的筛选条件，导出全部匹配记录。需要 system:post:export 权限。
     *
     * @param response 输出岗位数据 Excel 文件
     * @param sysPostExportDto 岗位筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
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
     * 获取岗位详情
     * 按岗位编号加载编辑所需的资料。需要 system:post:query 权限。
     *
     * @param request 岗位编号
     * @return 岗位资料及版本号
     */
    @PreAuthorize("@ss.hasPermi('system:post:query')")
    @PostMapping("/detail")
    public R<SysPostDetailVo> getInfo(@Valid @RequestBody SysPostDetailDto request) {
        return R.detail(SysPostConverter.sysPostToSysPostDetailVo(postService.selectPostById(request.getPostId())));
    }

    /**
     * 新增岗位
     * 校验岗位名称和编码的唯一性后创建岗位。需要 system:post:add 权限。
     *
     * @param sysPostCreateDto 岗位名称、编码、排序及状态
     * @return 岗位创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:post:add')")
    @Log(title = "岗位管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysPostCreateDto sysPostCreateDto) {
        return R.changed(postService.insertPost(SysPostConverter.sysPostCreateDtoToSysPost(sysPostCreateDto)));
    }

    /**
     * 修改岗位
     * 按版本校验并保存岗位信息。需要 system:post:edit 权限。
     *
     * @param sysPostEditDto 岗位编号、版本号及可编辑的岗位资料
     * @return 岗位修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:post:edit')")
    @Log(title = "岗位管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysPostEditDto sysPostEditDto) {
        return R.changed(postService.updatePost(SysPostConverter.sysPostEditDtoToSysPost(sysPostEditDto)));
    }

    /**
     * 删除岗位
     * 已分配给用户的岗位需先解除关联。需要 system:post:remove 权限。
     *
     * @param request 待删除的岗位编号列表
     * @return 岗位删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:post:remove')")
    @Log(title = "岗位管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysPostRemoveDto request) {
        return R.changed(postService.deletePostByIds(request.getPostIds()));
    }

    /**
     * 获取岗位选项
     * 读取岗位供用户表单选择，包含各岗位的状态。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 未分页的岗位选项列表
     */
    @PostMapping("/optionselect")
    public R<List<SysPostOptionVo>> optionselect(@RequestBody SysPostOptionsDto request) {
        return R.ok(postService.selectPostAll().stream()
                .map(SysPostConverter::sysPostToSysPostOptionVo).toList());
    }
}
