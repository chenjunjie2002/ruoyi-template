package com.ruoyi.common.utils.http;

import com.ruoyi.common.utils.StringUtils;
import nl.basjes.parse.useragent.UserAgent;
import nl.basjes.parse.useragent.UserAgentAnalyzer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UserAgent解析工具类
 *
 * @author ruoyi
 */
public class UserAgentUtils {
    /** 无法识别浏览器或操作系统时返回的空字符串。 */
    public static final String UNKNOWN = "";

    /** 提取 Chrome 主版本号。 */
    private static final Pattern CHROME_PATTERN = Pattern.compile("Chrome/(\\d+)(?:\\.\\d+)*");
    /** 提取 Firefox 主版本号。 */
    private static final Pattern FIREFOX_PATTERN = Pattern.compile("Firefox/(\\d+)(?:\\.\\d+)*");
    /** 提取 Edge 主版本号。 */
    private static final Pattern EDGE_PATTERN = Pattern.compile("Edg(?:e)?/(\\d+)(?:\\.\\d+)*");
    /** 提取 Safari 主版本号。 */
    private static final Pattern SAFARI_PATTERN = Pattern.compile("Version/(\\d+)(?:\\.\\d+)*");
    /** 提取 Opera 主版本号。 */
    private static final Pattern OPERA_PATTERN = Pattern.compile("Opera/(\\d+)(?:\\.\\d+)*");
    /** 提取 Internet Explorer 主版本号。 */
    private static final Pattern IE_PATTERN = Pattern.compile("(?:MSIE |Trident/.*rv:)(\\d+)(?:\\.\\d+)*");
    /** 提取三星浏览器主版本号。 */
    private static final Pattern SAMSUNG_PATTERN = Pattern.compile("SamsungBrowser/(\\d+)(?:\\.\\d+)*");
    /** 提取 UC 浏览器主版本号。 */
    private static final Pattern UC_PATTERN = Pattern.compile("UCBrowser/(\\d+)(?:\\.\\d+)*");
    /** 提取 QQ 浏览器主版本号。 */
    private static final Pattern QQ_PATTERN = Pattern.compile("QQBrowser/(\\d+)(?:\\.\\d+)*");
    /** 提取微信内置浏览器的客户端主版本号。 */
    private static final Pattern WECHAT_PATTERN = Pattern.compile("MicroMessenger/(\\d+)(?:\\.\\d+)*");
    /** 提取百度浏览器主版本号。 */
    private static final Pattern BAIDU_PATTERN = Pattern.compile("baidubrowser/(\\d+)(?:\\.\\d+)*");

    /** 提取 Windows NT 版本号。 */
    private static final Pattern WINDOWS_PATTERN = Pattern.compile("Windows NT (\\d+\\.\\d+)");
    /** 提取 macOS 版本号。 */
    private static final Pattern MACOS_PATTERN = Pattern.compile("Mac OS X (\\d+[_\\d]*)");
    /** 提取 Android 主版本号。 */
    private static final Pattern ANDROID_PATTERN = Pattern.compile("Android (\\d+)(?:\\.\\d+)*");
    /** 提取 iOS 主版本号。 */
    private static final Pattern IOS_PATTERN = Pattern.compile("OS[\\s_](\\d+)(?:_\\d+)*");
    /** 识别 Linux 系统标记。 */
    private static final Pattern LINUX_PATTERN = Pattern.compile("Linux");
    /** 识别 ChromeOS 系统标记。 */
    private static final Pattern CHROMEOS_PATTERN = Pattern.compile("CrOS");

    /** 复用的客户端标识解析器。 */
    private static final UserAgentAnalyzer userAgentAnalyzer = UserAgentAnalyzer
            .newBuilder().hideMatcherLoadStats()
            .withCache(5000)
            .showMinimalVersion()
            .withField(UserAgent.AGENT_NAME_VERSION)
            .withField(UserAgent.OPERATING_SYSTEM_NAME_VERSION)
            .build();

    /**
     * 从 User-Agent 解析浏览器，解析器未识别时按特征匹配。
     *
     * @param userAgent 请求中的 User-Agent
     * @return 浏览器名称及可用的版本信息
     */
    public static String getBrowser(String userAgent) {
        UserAgent.ImmutableUserAgent iua = userAgentAnalyzer.parse(userAgent);
        String agentNameVersion = iua.get(UserAgent.AGENT_NAME_VERSION).getValue();
        if (StringUtils.isBlank(agentNameVersion) || agentNameVersion.contains("??")) {
            return formatBrowser(userAgent);
        }
        return agentNameVersion;
    }

    /**
     * 从 User-Agent 解析操作系统，解析器未识别时按特征匹配。
     *
     * @param userAgent 请求中的 User-Agent
     * @return 系统名称及可用的版本信息
     */
    public static String getOperatingSystem(String userAgent) {
        UserAgent.ImmutableUserAgent iua = userAgentAnalyzer.parse(userAgent);
        String operatingSystemNameVersion = iua.get(UserAgent.OPERATING_SYSTEM_NAME_VERSION).getValue();
        if (StringUtils.isBlank(operatingSystemNameVersion) || operatingSystemNameVersion.contains("??")) {
            return formatOperatingSystem(userAgent);
        }
        return operatingSystemNameVersion;
    }

    /**
     * 按浏览器标识依次匹配并提取版本。
     *
     * @param browser 待识别的客户端标识
     * @return 浏览器显示名称或未知标识
     */
    private static String formatBrowser(String browser) {
        // Chrome系列浏览器
        Matcher chromeMatcher = CHROME_PATTERN.matcher(browser);
        if (chromeMatcher.find() && (browser.contains("Chrome") || browser.contains("CriOS"))) {
            return "Chrome" + chromeMatcher.group(1);
        }
        // Firefox
        Matcher firefoxMatcher = FIREFOX_PATTERN.matcher(browser);
        if (firefoxMatcher.find()) {
            return "Firefox" + firefoxMatcher.group(1);
        }
        // Edge浏览器
        Matcher edgeMatcher = EDGE_PATTERN.matcher(browser);
        if (edgeMatcher.find()) {
            return "Edge" + edgeMatcher.group(1);
        }
        // Safari浏览器（需排除Chrome）
        Matcher safariMatcher = SAFARI_PATTERN.matcher(browser);
        if (safariMatcher.find() && !browser.contains("Chrome")) {
            return "Safari" + safariMatcher.group(1);
        }
        // 微信内置浏览器
        Matcher wechatMatcher = WECHAT_PATTERN.matcher(browser);
        if (wechatMatcher.find()) {
            return "WeChat" + wechatMatcher.group(1);
        }
        // UC浏览器
        Matcher ucMatcher = UC_PATTERN.matcher(browser);
        if (ucMatcher.find()) {
            return "UC Browser" + ucMatcher.group(1);
        }
        // QQ浏览器
        Matcher qqMatcher = QQ_PATTERN.matcher(browser);
        if (qqMatcher.find()) {
            return "QQ Browser" + qqMatcher.group(1);
        }
        // 百度浏览器
        Matcher baiduMatcher = BAIDU_PATTERN.matcher(browser);
        if (baiduMatcher.find()) {
            return "Baidu Browser" + baiduMatcher.group(1);
        }
        // Samsung浏览器
        Matcher samsungMatcher = SAMSUNG_PATTERN.matcher(browser);
        if (samsungMatcher.find()) {
            return "Samsung Browser" + samsungMatcher.group(1);
        }
        // Opera浏览器
        Matcher operaMatcher = OPERA_PATTERN.matcher(browser);
        if (operaMatcher.find()) {
            return "Opera" + operaMatcher.group(1);
        }
        // IE浏览器
        Matcher ieMatcher = IE_PATTERN.matcher(browser);
        if (ieMatcher.find()) {
            return "Internet Explorer" + ieMatcher.group(1);
        }
        return UNKNOWN;
    }

    /**
     * 按操作系统标识匹配名称并格式化版本号。
     *
     * @param operatingSystem 待识别的客户端标识
     * @return 系统显示名称或未知标识
     */
    private static String formatOperatingSystem(String operatingSystem) {
        // Windows系统
        Matcher windowsMatcher = WINDOWS_PATTERN.matcher(operatingSystem);
        if (windowsMatcher.find()) {
            return "Windows" + getWindowsVersionDisplay(windowsMatcher.group(1));
        }
        // macOS系统
        Matcher macMatcher = MACOS_PATTERN.matcher(operatingSystem);
        if (macMatcher.find()) {
            String version = macMatcher.group(1).replace("_", ".");
            return "macOS" + extractMajorVersion(version);
        }
        // Android系统
        Matcher androidMatcher = ANDROID_PATTERN.matcher(operatingSystem);
        if (androidMatcher.find()) {
            return "Android" + extractMajorVersion(androidMatcher.group(1));
        }
        // iOS系统
        Matcher iosMatcher = IOS_PATTERN.matcher(operatingSystem);
        if (iosMatcher.find() && (operatingSystem.contains("iPhone") || operatingSystem.contains("iPad"))) {
            return "iOS" + extractMajorVersion(iosMatcher.group(1));
        }
        // Linux系统
        if (LINUX_PATTERN.matcher(operatingSystem).find() && !operatingSystem.contains("Android")) {
            return "Linux";
        }
        // Chrome OS
        if (CHROMEOS_PATTERN.matcher(operatingSystem).find()) {
            return "Chrome OS";
        }
        return UNKNOWN;
    }

    /**
     * 提取主版本数字并简化三位及以上的主版本号。
     *
     * @param fullVersion 原始版本字符串
     * @return 简化后的版本，解析失败时沿用输入
     */
    private static String extractMajorVersion(String fullVersion) {
        if (StringUtils.isEmpty(fullVersion)) {
            return StringUtils.EMPTY;
        }
        try {
            // 清理版本号中的非数字字符
            String cleanVersion = fullVersion.replaceAll("[^0-9.]", "");
            String[] parts = cleanVersion.split("\\.");
            if (parts.length > 0) {
                String firstPart = parts[0];
                if (firstPart.matches("\\d+")) {
                    int version = Integer.parseInt(firstPart);

                    // 处理三位数版本号（如142 -> 14）
                    if (version >= 100) {
                        return String.valueOf(version / 10);
                    }
                    return firstPart;
                }
            }
        } catch (NumberFormatException e) {
            // 版本号解析失败，返回原始值
        }
        return fullVersion;
    }

    /**
     * 将 Windows 内部版本号映射为展示版本。
     *
     * @param version User-Agent 中的 Windows NT 版本
     * @return 供日志显示的系统版本
     */
    private static String getWindowsVersionDisplay(String version) {
        switch (version) {
            case "10.0":
                return "10";
            case "6.3":
                return "8.1";
            case "6.2":
                return "8";
            case "6.1":
                return "7";
            case "6.0":
                return "Vista";
            case "5.1":
                return "XP";
            case "5.0":
                return "2000";
            default:
                return extractMajorVersion(version);
        }
    }
}
