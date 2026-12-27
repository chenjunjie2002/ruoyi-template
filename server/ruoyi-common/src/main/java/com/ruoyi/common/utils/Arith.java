package com.ruoyi.common.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 精确的浮点数运算
 *
 * @author ruoyi
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Arith {

    /**
     * 默认除法运算精度
     */
    private static final int DEF_DIV_SCALE = 10;

    /**
     * 按十进制表示计算两个浮点数之和。
     *
     * @param v1 第一个加数
     * @param v2 第二个加数
     * @return 两个加数之和
     */
    public static double add(double v1, double v2) {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.add(b2).doubleValue();
    }

    /**
     * 按十进制表示计算两个浮点数之差。
     *
     * @param v1 被减数
     * @param v2 减数
     * @return 被减数与减数的差
     */
    public static double sub(double v1, double v2) {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.subtract(b2).doubleValue();
    }

    /**
     * 按十进制表示计算两个浮点数的乘积。
     *
     * @param v1 第一个因数
     * @param v2 第二个因数
     * @return 两个因数的乘积
     */
    public static double mul(double v1, double v2) {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.multiply(b2).doubleValue();
    }

    /**
     * 按默认精度计算商，保留十位小数并四舍五入。
     *
     * @param v1 被除数
     * @param v2 非零除数
     * @return 按默认精度舍入的商
     * @throws ArithmeticException 除数为零时
     */
    public static double div(double v1, double v2) {
        return div(v1, v2, DEF_DIV_SCALE);
    }

    /**
     * 按指定小数位数计算商并四舍五入。
     *
     * @param v1 被除数
     * @param v2 非零除数
     * @param scale 保留的小数位数，不得为负
     * @return 按指定精度舍入的商
     * @throws ArithmeticException 除数为零时
     * @throws IllegalArgumentException 小数位数为负时
     */
    public static double div(double v1, double v2, int scale) {
        if (scale < 0) {
            throw new IllegalArgumentException(
                    "The scale must be a positive integer or zero");
        }
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        if (b1.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.doubleValue();
        }
        return b1.divide(b2, scale, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * 将浮点数四舍五入到指定小数位数。
     *
     * @param v 待舍入的数
     * @param scale 保留的小数位数，不得为负
     * @return 舍入后的浮点数
     * @throws IllegalArgumentException 小数位数为负时
     */
    public static double round(double v, int scale) {
        if (scale < 0) {
            throw new IllegalArgumentException(
                    "The scale must be a positive integer or zero");
        }
        BigDecimal b = new BigDecimal(Double.toString(v));
        return b.divide(BigDecimal.ONE, scale, RoundingMode.HALF_UP).doubleValue();
    }
}
