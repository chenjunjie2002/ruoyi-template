package com.ruoyi.system.feign;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** 年度节假日公告客户端，按年份读取上游发布的放假及补班安排。 */
@FeignClient(name = "holiday-cn", url = "${holiday.url}")
public interface HolidayFeign {
    /**
     * 按公告年度读取放假和补班安排。
     *
     * @param year 公告所属的公历年份
     * @return 上游年度公告，可能包含上一年十二月的安排
     */
    @Log(title = "获取{year}年节假日")
    @GetMapping("/{year}.json")
    HolidaySchedulePojo getYear(@PathVariable("year") int year);
}
