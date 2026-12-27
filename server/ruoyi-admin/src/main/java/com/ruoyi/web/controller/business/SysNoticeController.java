package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysNoticeConverter;
import com.ruoyi.common.core.domain.converter.SysNoticeReadConverter;
import com.ruoyi.common.core.domain.dto.SysNoticeCreateDto;
import com.ruoyi.common.core.domain.dto.SysNoticeDetailDto;
import com.ruoyi.common.core.domain.dto.SysNoticeEditDto;
import com.ruoyi.common.core.domain.dto.SysNoticeListDto;
import com.ruoyi.common.core.domain.dto.SysNoticeListTopDto;
import com.ruoyi.common.core.domain.dto.SysNoticeMarkAllDto;
import com.ruoyi.common.core.domain.dto.SysNoticeMarkReadDto;
import com.ruoyi.common.core.domain.dto.SysNoticeReadListDto;
import com.ruoyi.common.core.domain.dto.SysNoticeRemoveDto;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeDetailVo;
import com.ruoyi.common.core.domain.vo.SysNoticeListVo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysNoticeReadService;
import com.ruoyi.system.service.ISysNoticeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公告 信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/notice")
public class SysNoticeController {
    @Autowired
    private ISysNoticeService noticeService;

    @Autowired
    private ISysNoticeReadService noticeReadService;

    /**
     * 获取通知公告列表
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @PostMapping("/list")
    public PageRes<SysNoticeListVo> list(@Valid @RequestBody SysNoticeListDto sysNoticeListDto) {
        SysNoticeQueryPojo notice = SysNoticeConverter.sysNoticeListDtoToSysNoticeQueryPojo(sysNoticeListDto);
        return PageRes.from(noticeService.selectNoticeList(notice, sysNoticeListDto.toPage()), SysNoticeConverter::sysNoticeToSysNoticeListVo);
    }

    /**
     * 根据通知公告编号获取详细信息
     */
    @PostMapping("/detail")
    public R<SysNoticeDetailVo> getInfo(@Valid @RequestBody SysNoticeDetailDto request) {
        return R.detail(SysNoticeConverter.sysNoticeToSysNoticeDetailVo(noticeService.selectNoticeById(request.getNoticeId())));
    }

    /**
     * 新增通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:add')")
    @Log(title = "通知公告", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysNoticeCreateDto sysNoticeCreateDto) {
        return R.changed(noticeService.insertNotice(SysNoticeConverter.sysNoticeCreateDtoToSysNotice(sysNoticeCreateDto)));
    }

    /**
     * 修改通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:edit')")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysNoticeEditDto sysNoticeEditDto) {
        return R.changed(noticeService.updateNotice(SysNoticeConverter.sysNoticeEditDtoToSysNotice(sysNoticeEditDto)));
    }

    /**
     * 首页顶部公告列表（返回全部正常公告，带当前用户已读标记，最多5条）
     */
    @PostMapping("/listTop")
    public R<SysNoticeTopVo> listTop(@RequestBody SysNoticeListTopDto request) {
        return R.ok(noticeReadService.topNotices(SecurityUtils.getUserId()));
    }

    /**
     * 标记公告已读
     */
    @PostMapping("/markRead")
    public R<Void> markRead(@Valid @RequestBody SysNoticeMarkReadDto sysNoticeMarkReadDto) {
        noticeReadService.markRead(sysNoticeMarkReadDto.getNoticeId(), SecurityUtils.getUserId());
        return R.ok();
    }

    /**
     * 批量标记已读
     */
    @PostMapping("/markReadAll")
    public R<Void> markReadAll(@Valid @RequestBody SysNoticeMarkAllDto sysNoticeMarkAllDto) {
        noticeReadService.markReadBatch(SecurityUtils.getUserId(), sysNoticeMarkAllDto.getIds());
        return R.ok();
    }

    /**
     * 已读用户列表数据
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @PostMapping("/readUsers/list")
    public PageRes<SysNoticeReadUserVo> readUsersList(@Valid @RequestBody SysNoticeReadListDto sysNoticeReadListDto) {
        SysNoticeReadQueryPojo filter = SysNoticeReadConverter.sysNoticeReadListDtoToSysNoticeReadQueryPojo(sysNoticeReadListDto);
        return PageRes.from(noticeReadService.selectReadUsersByNoticeId(filter, sysNoticeReadListDto.toPage()));
    }

    /**
     * 删除通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:remove')")
    @Log(title = "通知公告", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysNoticeRemoveDto request) {
        return R.changed(noticeService.deleteNoticeByIds(request.getNoticeIds()));
    }
}
