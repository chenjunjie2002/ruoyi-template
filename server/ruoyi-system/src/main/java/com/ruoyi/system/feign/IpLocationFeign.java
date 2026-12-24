package com.ruoyi.system.feign;

import com.ruoyi.common.core.domain.dto.IpLocationDto;
import com.ruoyi.common.core.domain.vo.IpLocationVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "ip-location", url = "https://whois.pconline.com.cn", configuration = AddressUtils.class)
public interface IpLocationFeign {
    @GetMapping(value = "/ipJson.jsp", headers = "User-Agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
    IpLocationVo lookup(@SpringQueryMap IpLocationDto ipLocationDto);
}
