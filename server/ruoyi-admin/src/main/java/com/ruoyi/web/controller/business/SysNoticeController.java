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
 * 通知公告
 * 发布通知或公告，维护当前用户已读状态并查询阅读记录。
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
     * 分页查询通知公告
     * 按标题、类型、创建者及发布时间等条件筛选。需要 system:notice:list 权限。
     *
     * @param sysNoticeListDto 公告筛选条件和分页参数
     * @return 通知公告列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @PostMapping("/list")
    public PageRes<SysNoticeListVo> list(@Valid @RequestBody SysNoticeListDto sysNoticeListDto) {
        SysNoticeQueryPojo notice = SysNoticeConverter.sysNoticeListDtoToSysNoticeQueryPojo(sysNoticeListDto);
        return PageRes.from(noticeService.selectNoticeList(notice, sysNoticeListDto.toPage()), SysNoticeConverter::sysNoticeToSysNoticeListVo);
    }

    /**
     * 获取通知公告详情
     * 登录可读正常公告，已关闭的公告限具备公告查询、列表或修改权限的用户查看。记录已读状态需另行调用 markRead。
     *
     * @param request 公告编号
     * @return 公告详情及版本号
     */
    @PostMapping("/detail")
    public R<SysNoticeDetailVo> getInfo(@Valid @RequestBody SysNoticeDetailDto request) {
        return R.detail(SysNoticeConverter.sysNoticeToSysNoticeDetailVo(noticeService.selectNoticeById(request.getNoticeId())));
    }

    /**
     * 新增通知公告
     * 保存标题和正文，并登记正文中的文件引用。需要 system:notice:add 权限。
     *
     * @param sysNoticeCreateDto 公告标题、类型、正文和状态
     * @return 公告创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:notice:add')")
    @Log(title = "通知公告", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysNoticeCreateDto sysNoticeCreateDto) {
        return R.changed(noticeService.insertNotice(SysNoticeConverter.sysNoticeCreateDtoToSysNotice(sysNoticeCreateDto)));
    }

    /**
     * 修改通知公告
     * 按版本更新公告，提交正文时同步更新文件引用。需要 system:notice:edit 权限。
     *
     * @param sysNoticeEditDto 公告编号、版本号及编辑内容
     * @return 公告修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:notice:edit')")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysNoticeEditDto sysNoticeEditDto) {
        return R.changed(noticeService.updateNotice(SysNoticeConverter.sysNoticeEditDtoToSysNotice(sysNoticeEditDto)));
    }

    /**
     * 获取首页最新公告
     * 按创建时间倒序返回最多 5 条正常公告，未读数只统计本次返回的公告。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 公告摘要、当前用户的已读标记及未读数
     */
    @PostMapping("/listTop")
    public R<SysNoticeTopVo> listTop(@RequestBody SysNoticeListTopDto request) {
        return R.ok(noticeReadService.topNotices(SecurityUtils.getUserId()));
    }

    /**
     * 标记公告已读
     * 为当前用户记录阅读状态。重复标记不会新增重复的已读记录。需要登录。
     *
     * @param sysNoticeMarkReadDto 已阅读的公告编号
     * @return 已读标记结果
     */
    @PostMapping("/markRead")
    public R<Void> markRead(@Valid @RequestBody SysNoticeMarkReadDto sysNoticeMarkReadDto) {
        noticeReadService.markRead(sysNoticeMarkReadDto.getNoticeId(), SecurityUtils.getUserId());
        return R.ok();
    }

    /**
     * 批量标记公告已读
     * 只处理 ids 中的公告。包含已删除或已关闭的公告时整批失败。需要登录。
     *
     * @param sysNoticeMarkAllDto 已阅读的公告编号列表
     * @return 批量标记结果
     */
    @PostMapping("/markReadAll")
    public R<Void> markReadAll(@Valid @RequestBody SysNoticeMarkAllDto sysNoticeMarkAllDto) {
        noticeReadService.markReadBatch(SecurityUtils.getUserId(), sysNoticeMarkAllDto.getIds());
        return R.ok();
    }

    /**
     * 分页查询公告已读用户
     * 按公告编号查找阅读记录，关键字可匹配用户账号或昵称。需要 system:notice:list 权限。
     *
     * @param sysNoticeReadListDto 公告编号、用户筛选条件和分页参数
     * @return 已读用户、阅读时间及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:notice:list')")
    @PostMapping("/readUsers/list")
    public PageRes<SysNoticeReadUserVo> readUsersList(@Valid @RequestBody SysNoticeReadListDto sysNoticeReadListDto) {
        SysNoticeReadQueryPojo filter = SysNoticeReadConverter.sysNoticeReadListDtoToSysNoticeReadQueryPojo(sysNoticeReadListDto);
        return PageRes.from(noticeReadService.selectReadUsersByNoticeId(filter, sysNoticeReadListDto.toPage()));
    }

    /**
     * 删除通知公告
     * 同时移除对应的阅读记录并释放正文的文件引用。需要 system:notice:remove 权限。
     *
     * @param request 待删除的公告编号列表
     * @return 公告删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:notice:remove')")
    @Log(title = "通知公告", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysNoticeRemoveDto request) {
        return R.changed(noticeService.deleteNoticeByIds(request.getNoticeIds()));
    }
}
