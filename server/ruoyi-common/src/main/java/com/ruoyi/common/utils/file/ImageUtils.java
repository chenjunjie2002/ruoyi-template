package com.ruoyi.common.utils.file;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.spring.SpringUtils;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

/** Excel 图片读取。远程字节由系统模块的 OpenFeign 客户端提供。 */
public interface ImageUtils {
    byte[] download(URI target);

    static byte[] getImage(String path) throws IOException {
        if (StrUtil.startWithAny(path, "http://", "https://")) {
            URI target = URI.create(path);
            if (target.getHost() == null || target.getRawUserInfo() != null) {
                throw new IOException("图片地址非法");
            }
            return SpringUtils.getBean(ImageUtils.class).download(target);
        }
        if (!StrUtil.startWith(path, Constants.RESOURCE_PREFIX + "/")) {
            throw new IOException("图片地址非法");
        }
        Path profile = Path.of(RuoYiConfig.getProfile()).toRealPath();
        String name = path.substring(Constants.RESOURCE_PREFIX.length() + 1);
        Path file = profile.resolve(name).normalize();
        if (!file.startsWith(profile) || !file.toRealPath().startsWith(profile) || !Files.isRegularFile(file)) {
            throw new IOException("图片地址非法");
        }
        return Files.readAllBytes(file);
    }
}
