package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysNoticeConverter;
import com.ruoyi.common.core.domain.converter.SysNoticeReadConverter;
import com.ruoyi.common.core.domain.dto.SysNoticeCreateDto;
import com.ruoyi.common.core.domain.dto.SysNoticeEditDto;
import com.ruoyi.common.core.domain.dto.SysNoticeListDto;
import com.ruoyi.common.core.domain.dto.SysNoticeMarkAllDto;
import com.ruoyi.common.core.domain.dto.SysNoticeMarkReadDto;
import com.ruoyi.common.core.domain.dto.SysNoticeReadListDto;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysNoticeRead;
import com.ruoyi.common.core.domain.vo.SysNoticeDetailVo;
import com.ruoyi.common.core.domain.vo.SysNoticeListVo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysNoticeReadService;
import com.ruoyi.system.service.ISysNoticeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 公告 信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/notice")
public class SysNoticeController extends BaseController {
    @Autowired
    private ISysNoticeService noticeService;

    @Autowired
    private ISysNoticeReadService noticeReadService;

    /**
     * 获取通知公告列表
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @GetMapping("/list")
    public TableDataInfo<SysNoticeListVo> list(SysNoticeListDto sysNoticeListDto) {
        SysNotice notice = SysNoticeConverter.sysNoticeListDtoToSysNotice(sysNoticeListDto);
        startPage();
        return getDataTable(noticeService.selectNoticeList(notice), SysNoticeConverter::sysNoticeToSysNoticeListVo);
    }

    /**
     * 根据通知公告编号获取详细信息
     */
    @GetMapping(value = "/{noticeId}")
    public R<SysNoticeDetailVo> getInfo(@PathVariable String noticeId) {
        return R.ok(SysNoticeConverter.sysNoticeToSysNoticeDetailVo(noticeService.selectNoticeById(noticeId)));
    }

    /**
     * 新增通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:add')")
    @Log(title = "通知公告", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysNoticeCreateDto sysNoticeCreateDto) {
        return toResult(noticeService.insertNotice(SysNoticeConverter.sysNoticeCreateDtoToSysNotice(sysNoticeCreateDto)));
    }

    /**
     * 修改通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:edit')")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysNoticeEditDto sysNoticeEditDto) {
        return toResult(noticeService.updateNotice(SysNoticeConverter.sysNoticeEditDtoToSysNotice(sysNoticeEditDto)));
    }

    /**
     * 首页顶部公告列表（返回全部正常公告，带当前用户已读标记，最多5条）
     */
    @GetMapping("/listTop")
    public R<SysNoticeTopVo> listTop() {
        return R.ok(noticeReadService.topNotices(getUserId()));
    }

    /**
     * 标记公告已读
     */
    @PostMapping("/markRead")
    public R<Void> markRead(@Valid SysNoticeMarkReadDto sysNoticeMarkReadDto) {
        noticeReadService.markRead(sysNoticeMarkReadDto.getNoticeId(), getUserId());
        return R.ok();
    }

    /**
     * 批量标记已读
     */
    @PostMapping("/markReadAll")
    public R<Void> markReadAll(@Valid SysNoticeMarkAllDto sysNoticeMarkAllDto) {
        noticeReadService.markReadBatch(getUserId(), Convert.toStrArray(sysNoticeMarkAllDto.getIds()));
        return R.ok();
    }

    /**
     * 已读用户列表数据
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @GetMapping("/readUsers/list")
    public TableDataInfo<SysNoticeReadUserVo> readUsersList(SysNoticeReadListDto sysNoticeReadListDto) {
        SysNoticeRead filter = SysNoticeReadConverter.sysNoticeReadListDtoToSysNoticeRead(sysNoticeReadListDto);
        startPage();
        return getDataTable(noticeReadService.selectReadUsersByNoticeId(filter));
    }

    /**
     * 删除通知公告
     */
    @PreAuthorize("@ss.hasPermi('system:notice:remove')")
    @Log(title = "通知公告", businessType = BusinessType.DELETE)
    @DeleteMapping("/{noticeIds}")
    public R<Void> remove(@PathVariable String[] noticeIds) {
        return toResult(noticeService.deleteNoticeByIds(noticeIds));
    }
}
