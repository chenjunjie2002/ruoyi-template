package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysHolidayService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static com.ruoyi.common.constant.HolidayConstants.SYNC_PERMISSION;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/holiday")
public class SysHolidayController {
    private final ISysHolidayService holidayService;

    /** 各业务页的日期选择器也需要读取节假日。 */
    @GetMapping("/{year}")
    public R<HolidayCalendarVo> getYear(@PathVariable int year) {
        return R.ok(holidayService.getYear(year));
    }

    @PostMapping("/sync/{year}")
    @PreAuthorize("@ss.hasPermi('" + SYNC_PERMISSION + "')")
    @Log(title = "节假日同步", businessType = BusinessType.UPDATE)
    public R<Void> sync(@PathVariable int year) {
        holidayService.refreshYear(year);
        return R.ok();
    }
}
