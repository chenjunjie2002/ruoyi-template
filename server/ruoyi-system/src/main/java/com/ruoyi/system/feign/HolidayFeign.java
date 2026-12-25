package com.ruoyi.system.feign;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "holiday-cn", url = "${holiday.url}")
public interface HolidayFeign {
    @Log(title = "获取{year}年节假日")
    @GetMapping("/{year}.json")
    HolidaySchedulePojo getYear(@PathVariable("year") int year);
}
