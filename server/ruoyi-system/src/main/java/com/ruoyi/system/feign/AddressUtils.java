package com.ruoyi.system.feign;

import cn.hutool.core.util.CharsetUtil;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.dto.IpLocationDto;
import com.ruoyi.common.core.domain.vo.IpLocationVo;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import feign.Response;
import feign.codec.Decoder;
import lombok.extern.log4j.Log4j2;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;

/**
 * 地址接口的 GBK 解码仅注册在该 Feign 客户端的子上下文。
 */
@Log4j2
public class AddressUtils implements Decoder {
    private static final String UNKNOWN = "XX XX";

    public static String getRealAddressByIP(String ip) {
        if (IpUtils.internalIp(ip)) {
            return "内网IP";
        }
        if (!RuoYiConfig.isAddressEnabled()) {
            return UNKNOWN;
        }
        try {
            IpLocationVo location = SpringUtils.getBean(IpLocationFeign.class).lookup(new IpLocationDto(ip, true));
            if (location != null) {
                return location.getPro() + " " + location.getCity();
            }
            log.error("获取地理位置异常 {}", ip);
        } catch (RuntimeException ex) {
            log.error("获取地理位置异常 {}", ip, ex);
        }
        return UNKNOWN;
    }

    @Override
    public IpLocationVo decode(Response response, Type type) throws IOException {
        if (response.body() == null) {
            return null;
        }
        try (InputStream input = response.body().asInputStream()) {
            return JSON.parseObject(new String(input.readAllBytes(), CharsetUtil.CHARSET_GBK), IpLocationVo.class);
        }
    }
}
