package com.ruoyi.common.utils.uuid;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 按时间、机器标识和独立计数器生成通用或上传序列号。
 *
 * @author ruoyi
 */
public class Seq {
    /** 通用序列类型。 */
    public static final String commSeqType = "COMMON";

    /** 上传序列类型。 */
    public static final String uploadSeqType = "UPLOAD";

    /** 通用序列独立使用的循环计数器。 */
    private static AtomicInteger commSeq = new AtomicInteger(1);

    /** 上传序列独立使用的循环计数器。 */
    private static AtomicInteger uploadSeq = new AtomicInteger(1);

    /** 追加到时间部分之后的机器标识。 */
    private static final String machineCode = "A";

    /**
     * 获取通用序列号
     *
     * @return 序列值
     */
    public static String getId() {
        return getId(commSeqType);
    }

    /**
     * 按类型选择上传或通用计数器，生成带时间和机器标识的序列号。
     *
     * @param type 序列类型
     * @return 含三位循环计数值的序列号
     */
    public static String getId(String type) {
        AtomicInteger atomicInt = commSeq;
        if (uploadSeqType.equals(type)) {
            atomicInt = uploadSeq;
        }
        return getId(atomicInt, 3);
    }

    /**
     * 拼接当前时间、机器标识及指定宽度的计数值。
     *
     * @param atomicInt 独立递增的计数器
     * @param length 计数部分的位数
     * @return 由时间、机器标识和计数值组成的序列号
     */
    public static String getId(AtomicInteger atomicInt, int length) {
        String result = DateUtils.dateTimeNow();
        result += machineCode;
        result += getSeq(atomicInt, length);
        return result;
    }

    /**
     * 取出计数值并递增，到达指定位数的上限后复位。
     *
     * @param atomicInt 循环计数器
     * @param length 输出位数
     * @return 左侧补零的计数值
     */
    private synchronized static String getSeq(AtomicInteger atomicInt, int length) {
        // 先取值再+1
        int value = atomicInt.getAndIncrement();

        // 如果更新后值>=10 的 (length)幂次方则重置为1
        int maxSeq = (int) Math.pow(10, length);
        if (atomicInt.get() >= maxSeq) {
            atomicInt.set(1);
        }
        // 转字符串，用0左补齐
        return StringUtils.padl(value, length);
    }
}
