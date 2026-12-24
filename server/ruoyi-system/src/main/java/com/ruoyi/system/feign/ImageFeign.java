package com.ruoyi.system.feign;

import com.ruoyi.common.utils.file.ImageUtils;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.net.URI;

/** Excel 图片由每次调用传入完整的 HTTP(S) URI，禁止回落到固定站点。 */
@FeignClient(name = "excel-image", url = "https://invalid.invalid")
public interface ImageFeign extends ImageUtils {
    @Override
    @GetMapping
    byte[] download(URI target);
}
