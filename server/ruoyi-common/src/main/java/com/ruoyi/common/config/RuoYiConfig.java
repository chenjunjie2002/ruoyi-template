package com.ruoyi.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;

/**
 * 读取项目相关配置
 *
 * @author ruoyi
 */
@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "ruoyi")
public class RuoYiConfig {
    /**
     * 项目名称
     */
    private String name;

    /**
     * 版本
     */
    private String version;

    /**
     * 版权年份
     */
    private String copyrightYear;

    /**
     * 上传路径
     */
    @Getter
    private static String profile;

    /**
     * 获取地址开关
     */
    @Getter
    private static boolean addressEnabled;

    /**
     * 验证码类型
     */
    @Getter
    private static String captchaType;

    /**
     * 将绑定的文件根目录写入共享路径配置。
     *
     * @param profile 本地文件根目录
     */
    public void setProfile(String profile) {
        RuoYiConfig.profile = profile;
    }

    /**
     * 设置是否启用 IP 属地查询。
     *
     * @param addressEnabled 启用查询时为 true
     */
    public void setAddressEnabled(boolean addressEnabled) {
        RuoYiConfig.addressEnabled = addressEnabled;
    }

    /**
     * 设置生成图形验证码时使用的题型。
     *
     * @param captchaType 验证码类型，math 表示算术题，char 表示字符
     */
    public void setCaptchaType(String captchaType) {
        RuoYiConfig.captchaType = captchaType;
    }

    /**
     * 根据文件根目录计算头像目录。
     *
     * @return 本地头像保存路径
     */
    public static String getAvatarPath() {
        return getProfile() + "/avatar";
    }

    /**
     * 根据文件根目录计算下载目录。
     *
     * @return 包含末尾路径分隔符的下载目录
     */
    public static String getDownloadPath() {
        return getProfile() + "/download/";
    }

    /**
     * 根据文件根目录计算业务上传目录。
     *
     * @return 本地上传文件路径
     */
    public static String getUploadPath() {
        return getProfile() + "/upload";
    }

    /**
     * 优先以构建时间标识服务版本，缺少构建信息时使用配置版本。
     *
     * @param build 构建元数据，IDE 启动时可为空
     * @return 构建时间的毫秒时间戳字符串或配置版本号
     */
    public String resolveVersion(BuildProperties build) {
        // IDE 直接启动时使用配置版本，避免进程重启导致版本变化。
        return build == null || build.getTime() == null ? version : Long.toString(build.getTime().toEpochMilli());
    }
}
