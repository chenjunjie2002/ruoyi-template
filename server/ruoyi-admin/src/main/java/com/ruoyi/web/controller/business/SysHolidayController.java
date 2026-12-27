package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysHolidaySyncDto;
import com.ruoyi.common.core.domain.dto.SysHolidayYearDto;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysHolidayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ruoyi.common.constant.HolidayConstants.SYNC_PERMISSION;

/**
 * 节假日日历
 * 读取本地年度日历，按需同步外部放假与调休公告。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/system/holiday")
public class SysHolidayController {
    private final ISysHolidayService holidayService;

    /**
     * 获取年度日历
     * 按公历年读取每日工作属性及节日事件，缺少日期时本地补齐，不触发外部同步。需要登录。
     *
     * @param request 公历年份
     * @return 全年逐日数据和最近一次公告同步时间
     */
    @PostMapping("/detail")
    public R<HolidayCalendarVo> getYear(@Valid @RequestBody SysHolidayYearDto request) {
        return R.ok(holidayService.getYear(request.getYear()));
    }

    /**
     * 同步年度节假日公告
     * 拉取并校验指定年份的放假与调休安排，成功后可重新查询日历。需要 tool:calendar:sync 权限。
     *
     * @param request 要同步的公历年份
     * @return 公告同步结果
     */
    @PostMapping("/sync")
    @PreAuthorize("@ss.hasPermi('" + SYNC_PERMISSION + "')")
    @Log(title = "节假日同步", businessType = BusinessType.UPDATE)
    public R<Void> sync(@Valid @RequestBody SysHolidaySyncDto request) {
        holidayService.refreshYear(request.getYear());
        return R.ok();
    }
}
