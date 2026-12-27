package com.ruoyi.common.utils.sign;


import lombok.extern.log4j.Log4j2;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 计算并格式化 MD5 消息摘要。
 *
 * @author ruoyi
 */
@Log4j2
public class Md5Utils {
    /**
     * 按 UTF-8 读取文本并计算 MD5 摘要。
     *
     * @param s 待计算的文本
     * @return 摘要字节，计算失败时为 null
     */
    private static byte[] md5(String s) {
        MessageDigest algorithm;
        try {
            algorithm = MessageDigest.getInstance("MD5");
            algorithm.reset();
            algorithm.update(s.getBytes("UTF-8"));
            byte[] messageDigest = algorithm.digest();
            return messageDigest;
        } catch (Exception e) {
            log.error("MD5 Error...", e);
        }
        return null;
    }

    /**
     * 逐字节转换为两位小写十六进制字符。
     *
     * @param hash 摘要字节数组
     * @return 十六进制摘要，输入为 null 时返回 null
     */
    private static final String toHex(byte hash[]) {
        if (hash == null) {
            return null;
        }
        StringBuffer buf = new StringBuffer(hash.length * 2);
        int i;

        for (i = 0; i < hash.length; i++) {
            if ((hash[i] & 0xff) < 0x10) {
                buf.append("0");
            }
            buf.append(Long.toString(hash[i] & 0xff, 16));
        }
        return buf.toString();
    }

    /**
     * 生成文本的十六进制 MD5 摘要。
     *
     * @param s 原始字符串
     * @return 摘要文本，转换异常时返回原文
     */
    public static String hash(String s) {
        try {
            return new String(toHex(md5(s)).getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("not supported charset", e);
            return s;
        }
    }
}
