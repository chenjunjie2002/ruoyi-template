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

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/holiday")
public class SysHolidayController {
    private final ISysHolidayService holidayService;

    /**
     * 各业务页的日期选择器也需要读取节假日。
     */
    @PostMapping("/detail")
    public R<HolidayCalendarVo> getYear(@Valid @RequestBody SysHolidayYearDto request) {
        return R.ok(holidayService.getYear(request.getYear()));
    }

    @PostMapping("/sync")
    @PreAuthorize("@ss.hasPermi('" + SYNC_PERMISSION + "')")
    @Log(title = "节假日同步", businessType = BusinessType.UPDATE)
    public R<Void> sync(@Valid @RequestBody SysHolidaySyncDto request) {
        holidayService.refreshYear(request.getYear());
        return R.ok();
    }
}
