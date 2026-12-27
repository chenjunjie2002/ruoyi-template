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

/** 查询 IP 所属省市，仅为属地查询客户端注册 GBK 响应解码器。 */
@Log4j2
public class AddressUtils implements Decoder {
    /** 关闭属地查询或上游查询失败时的占位地址。 */
    private static final String UNKNOWN = "XX XX";

    /**
     * 解析 IP 所属省市。内网地址直接标记，关闭查询或上游异常时使用占位值。
     *
     * @param ip 待解析的 IP 地址
     * @return 省市文本、内网标记或未知地址占位值
     */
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

    /**
     * 按 GBK 解码上游属地接口的 JSON 响应。
     *
     * @param response 上游 HTTP 响应
     * @param type Feign 声明的返回类型，当前客户端固定解析为属地信息
     * @return 省市信息，缺少响应体时返回 null
     * @throws IOException 读取或关闭响应流失败
     */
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
