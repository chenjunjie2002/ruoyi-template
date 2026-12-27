package com.ruoyi.common.core.text;

import com.ruoyi.common.utils.StringUtils;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 字符集工具类
 *
 * @author ruoyi
 */
public class CharsetKit {
    /**
     * ISO-8859-1
     */
    public static final String ISO_8859_1 = "ISO-8859-1";
    /**
     * UTF-8
     */
    public static final String UTF_8 = "UTF-8";
    /**
     * GBK
     */
    public static final String GBK = "GBK";

    /**
     * ISO-8859-1
     */
    public static final Charset CHARSET_ISO_8859_1 = Charset.forName(ISO_8859_1);
    /**
     * UTF-8
     */
    public static final Charset CHARSET_UTF_8 = Charset.forName(UTF_8);
    /**
     * GBK
     */
    public static final Charset CHARSET_GBK = Charset.forName(GBK);

    /**
     * 按名称加载字符集，名称为空时使用系统默认字符集。
     *
     * @param charset 字符集名称
     * @return 对应的字符集
     */
    public static Charset charset(String charset) {
        return StringUtils.isEmpty(charset) ? Charset.defaultCharset() : Charset.forName(charset);
    }

    /**
     * 将文本按源字符集编码，再以目标字符集解码。
     *
     * @param source 待转码的文本
     * @param srcCharset 编码时使用的字符集
     * @param destCharset 解码时使用的字符集
     * @return 重新解码的文本
     */
    public static String convert(String source, String srcCharset, String destCharset) {
        return convert(source, Charset.forName(srcCharset), Charset.forName(destCharset));
    }

    /**
     * 将文本按源字符集编码，再以目标字符集解码。
     *
     * @param source 待转码的文本
     * @param srcCharset 编码时使用的字符集
     * @param destCharset 解码时使用的字符集
     * @return 重新解码的文本
     */
    public static String convert(String source, Charset srcCharset, Charset destCharset) {
        if (null == srcCharset) {
            srcCharset = StandardCharsets.ISO_8859_1;
        }

        if (null == destCharset) {
            destCharset = StandardCharsets.UTF_8;
        }

        if (StringUtils.isEmpty(source) || srcCharset.equals(destCharset)) {
            return source;
        }
        return new String(source.getBytes(srcCharset), destCharset);
    }

    /**
     * 读取当前系统的默认字符集。
     *
     * @return 默认字符集名称
     */
    public static String systemCharset() {
        return Charset.defaultCharset().name();
    }
}
