package com.ruoyi.system.feign;

import com.ruoyi.common.core.domain.dto.IpLocationDto;
import com.ruoyi.common.core.domain.vo.IpLocationVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.web.bind.annotation.GetMapping;

/** IP 属地查询客户端，根据地址获取省市信息。 */
@FeignClient(name = "ip-location", url = "https://whois.pconline.com.cn", configuration = AddressUtils.class)
public interface IpLocationFeign {
    /**
     * 查询公网 IP 所属省市。
     *
     * @param ipLocationDto IP 地址及 JSON 格式开关
     * @return 上游返回的省市信息
     */
    @GetMapping(value = "/ipJson.jsp", headers = "User-Agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
    IpLocationVo lookup(@SpringQueryMap IpLocationDto ipLocationDto);
}
