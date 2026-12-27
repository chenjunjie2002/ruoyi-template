package com.ruoyi.common.core.text;

import com.ruoyi.common.utils.StringUtils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.text.NumberFormat;
import java.util.Set;

/**
 * 类型转换器
 *
 * @author ruoyi
 */
public class Convert {
    /**
     * 获取非空对象的字符串表示。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为 null时使用的默认值
     * @return 转换后的字符串，输入为 null时返回默认值
     */
    public static String toStr(Object value, String defaultValue) {
        if (null == value) {
            return defaultValue;
        }
        if (value instanceof String) {
            return (String) value;
        }
        return value.toString();
    }

    /**
     * 调用非空对象的字符串表示。
     *
     * @param value 待转换的对象
     * @return 转换后的字符串，输入为 null时返回 null
     */
    public static String toStr(Object value) {
        return toStr(value, null);
    }

    /**
     * 保留字符值或取非空白文本的首个字符。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的字符，输入为空或无法解析时返回默认值
     */
    public static Character toChar(Object value, Character defaultValue) {
        if (null == value) {
            return defaultValue;
        }
        if (value instanceof Character) {
            return (Character) value;
        }

        final String valueStr = toStr(value, null);
        return StringUtils.isEmpty(valueStr) ? defaultValue : valueStr.charAt(0);
    }

    /**
     * 保留字符值或取非空白文本的首个字符。
     *
     * @param value 待转换的对象
     * @return 转换后的字符，输入为空或无法解析时返回 null
     */
    public static Character toChar(Object value) {
        return toChar(value, null);
    }

    /**
     * 将输入转换为字节。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的字节，输入为空或无法解析时返回默认值
     */
    public static Byte toByte(Object value, Byte defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Byte) {
            return (Byte) value;
        }
        if (value instanceof Number) {
            return ((Number) value).byteValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return Byte.parseByte(valueStr);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为字节。
     *
     * @param value 待转换的对象
     * @return 转换后的字节，输入为空或无法解析时返回 null
     */
    public static Byte toByte(Object value) {
        return toByte(value, null);
    }

    /**
     * 将输入转换为短整数。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的短整数，输入为空或无法解析时返回默认值
     */
    public static Short toShort(Object value, Short defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Short) {
            return (Short) value;
        }
        if (value instanceof Number) {
            return ((Number) value).shortValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return Short.parseShort(valueStr.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为短整数。
     *
     * @param value 待转换的对象
     * @return 转换后的短整数，输入为空或无法解析时返回 null
     */
    public static Short toShort(Object value) {
        return toShort(value, null);
    }

    /**
     * 保留数值对象或使用当前区域格式解析文本。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的数值，输入为空或无法解析时返回默认值
     */
    public static Number toNumber(Object value, Number defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return (Number) value;
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return NumberFormat.getInstance().parse(valueStr);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 保留数值对象或使用当前区域格式解析文本。
     *
     * @param value 待转换的对象
     * @return 转换后的数值，输入为空或无法解析时返回 null
     */
    public static Number toNumber(Object value) {
        return toNumber(value, null);
    }

    /**
     * 将输入转换为整数。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的整数，输入为空或无法解析时返回默认值
     */
    public static Integer toInt(Object value, Integer defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(valueStr.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为整数。
     *
     * @param value 待转换的对象
     * @return 转换后的整数，输入为空或无法解析时返回 null
     */
    public static Integer toInt(Object value) {
        return toInt(value, null);
    }

    /**
     * 按逗号拆分文本并逐项转成整数。
     *
     * @param str 逗号分隔的文本
     * @return 转换后的数组，无法解析的项填 0
     */
    public static Integer[] toIntArray(String str) {
        return toIntArray(",", str);
    }

    /**
     * 按逗号拆分文本并逐项转成长整数。
     *
     * @param str 逗号分隔的文本
     * @return 转换后的数组，无法解析的项填 null
     */
    public static Long[] toLongArray(String str) {
        return toLongArray(",", str);
    }

    /**
     * 按给定模式拆分文本并逐项转成整数。
     *
     * @param split 分隔符正则表达式
     * @param str 待拆分的文本
     * @return 转换后的数组，无法解析的项填 0
     */
    public static Integer[] toIntArray(String split, String str) {
        if (StringUtils.isEmpty(str)) {
            return new Integer[]{};
        }
        String[] arr = str.split(split);
        final Integer[] ints = new Integer[arr.length];
        for (int i = 0; i < arr.length; i++) {
            final Integer v = toInt(arr[i], 0);
            ints[i] = v;
        }
        return ints;
    }

    /**
     * 按给定模式拆分文本并逐项转成长整数。
     *
     * @param split 分隔符正则表达式
     * @param str 待拆分的文本
     * @return 转换后的数组，无法解析的项填 null
     */
    public static Long[] toLongArray(String split, String str) {
        if (StringUtils.isEmpty(str)) {
            return new Long[]{};
        }
        String[] arr = str.split(split);
        final Long[] longs = new Long[arr.length];
        for (int i = 0; i < arr.length; i++) {
            final Long v = toLong(arr[i], null);
            longs[i] = v;
        }
        return longs;
    }

    /**
     * 按逗号拆分文本。
     *
     * @param str 逗号分隔的文本
     * @return 拆分结果，空输入返回空数组
     */
    public static String[] toStrArray(String str) {
        if (StringUtils.isEmpty(str)) {
            return new String[]{};
        }
        return toStrArray(",", str);
    }

    /**
     * 按正则表达式将字符串拆分为多段。
     *
     * @param split 分隔符正则表达式
     * @param str 待拆分的文本
     * @return 拆分后的各段文本
     */
    public static String[] toStrArray(String split, String str) {
        return str.split(split);
    }

    /**
     * 将输入转换为长整数，支持科学计数法。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的长整数，输入为空或无法解析时返回默认值
     */
    public static Long toLong(Object value, Long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Long) {
            return (Long) value;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            // 支持科学计数法
            return new BigDecimal(valueStr.trim()).longValue();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为长整数，支持科学计数法。
     *
     * @param value 待转换的对象
     * @return 转换后的长整数，输入为空或无法解析时返回 null
     */
    public static Long toLong(Object value) {
        return toLong(value, null);
    }

    /**
     * 将输入转换为双精度浮点数，支持科学计数法。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的双精度浮点数，输入为空或无法解析时返回默认值
     */
    public static Double toDouble(Object value, Double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Double) {
            return (Double) value;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            // 支持科学计数法
            return new BigDecimal(valueStr.trim()).doubleValue();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为双精度浮点数，支持科学计数法。
     *
     * @param value 待转换的对象
     * @return 转换后的双精度浮点数，输入为空或无法解析时返回 null
     */
    public static Double toDouble(Object value) {
        return toDouble(value, null);
    }

    /**
     * 将输入转换为单精度浮点数。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的单精度浮点数，输入为空或无法解析时返回默认值
     */
    public static Float toFloat(Object value, Float defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Float) {
            return (Float) value;
        }
        if (value instanceof Number) {
            return ((Number) value).floatValue();
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return Float.parseFloat(valueStr.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为单精度浮点数。
     *
     * @param value 待转换的对象
     * @return 转换后的单精度浮点数，输入为空或无法解析时返回 null
     */
    public static Float toFloat(Object value) {
        return toFloat(value, null);
    }

    /**
     * 将输入转换为布尔值，支持 true、yes、ok、1、是和 false、no、0、否。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的布尔值，输入为空或无法解析时返回默认值
     */
    public static Boolean toBool(Object value, Boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        valueStr = valueStr.trim().toLowerCase();
        switch (valueStr) {
            case "true":
            case "yes":
            case "ok":
            case "1":
            case "是":
                return true;
            case "false":
            case "no":
            case "0":
            case "否":
                return false;
            default:
                return defaultValue;
        }
    }

    /**
     * 将输入转换为布尔值，支持 true、yes、ok、1、是和 false、no、0、否。
     *
     * @param value 待转换的对象
     * @return 转换后的布尔值，输入为空或无法解析时返回 null
     */
    public static Boolean toBool(Object value) {
        return toBool(value, null);
    }

    /**
     * 按枚举常量名称解析输入，也接受目标枚举的实例。
     *
     * @param <E> 要解析的枚举类型
     * @param clazz 目标枚举类
     * @param value 枚举实例或常量名
     * @param defaultValue 输入为空或解析失败时的替代值
     * @return 匹配的枚举常量或默认值
     */
    public static <E extends Enum<E>> E toEnum(Class<E> clazz, Object value, E defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (clazz.isAssignableFrom(value.getClass())) {
            @SuppressWarnings("unchecked")
            E myE = (E) value;
            return myE;
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(clazz, valueStr);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 按枚举常量名称解析输入，也接受目标枚举的实例。
     *
     * @param <E> 要解析的枚举类型
     * @param clazz 目标枚举类
     * @param value 枚举实例或常量名
     * @return 匹配的枚举常量，解析失败时为 null
     */
    public static <E extends Enum<E>> E toEnum(Class<E> clazz, Object value) {
        return toEnum(clazz, value, null);
    }

    /**
     * 将输入转换为任意精度整数。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的任意精度整数，输入为空或无法解析时返回默认值
     */
    public static BigInteger toBigInteger(Object value, BigInteger defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof BigInteger) {
            return (BigInteger) value;
        }
        if (value instanceof Long) {
            return BigInteger.valueOf((Long) value);
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return new BigInteger(valueStr);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为任意精度整数。
     *
     * @param value 待转换的对象
     * @return 转换后的任意精度整数，输入为空或无法解析时返回 null
     */
    public static BigInteger toBigInteger(Object value) {
        return toBigInteger(value, null);
    }

    /**
     * 将输入转换为高精度十进制数。
     *
     * @param value 待转换的对象
     * @param defaultValue 输入为空或无法解析时使用的默认值
     * @return 转换后的高精度十进制数，输入为空或无法解析时返回默认值
     */
    public static BigDecimal toBigDecimal(Object value, BigDecimal defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Long) {
            return new BigDecimal((Long) value);
        }
        if (value instanceof Double) {
            return BigDecimal.valueOf((Double) value);
        }
        if (value instanceof Integer) {
            return new BigDecimal((Integer) value);
        }
        final String valueStr = toStr(value, null);
        if (StringUtils.isEmpty(valueStr)) {
            return defaultValue;
        }
        try {
            return new BigDecimal(valueStr);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将输入转换为高精度十进制数。
     *
     * @param value 待转换的对象
     * @return 转换后的高精度十进制数，输入为空或无法解析时返回 null
     */
    public static BigDecimal toBigDecimal(Object value) {
        return toBigDecimal(value, null);
    }

    /**
     * 将对象转为文本，字节数组和字节缓冲区按 UTF-8 解码。
     *
     * @param obj 待转换的对象
     * @return 对象的文本表示，输入为 null 时返回 null
     */
    public static String utf8Str(Object obj) {
        return str(obj, CharsetKit.CHARSET_UTF_8);
    }

    /**
     * 将对象转为文本，字节数据使用指定名称的字符集解码。
     *
     * @param obj 待转换的对象
     * @param charsetName 字节解码使用的字符集名称
     * @return 对象的文本表示，输入为 null 时返回 null
     */
    public static String str(Object obj, String charsetName) {
        return str(obj, Charset.forName(charsetName));
    }

    /**
     * 将对象转为文本，字节数组和字节缓冲区按指定字符集解码。
     *
     * @param obj 待转换的对象
     * @param charset 字节解码使用的字符集
     * @return 对象的文本表示，输入为 null 时返回 null
     */
    public static String str(Object obj, Charset charset) {
        if (null == obj) {
            return null;
        }

        if (obj instanceof String) {
            return (String) obj;
        } else if (obj instanceof byte[] || obj instanceof Byte[]) {
            if (obj instanceof byte[]) {
                return str((byte[]) obj, charset);
            } else {
                Byte[] bytes = (Byte[]) obj;
                int length = bytes.length;
                byte[] dest = new byte[length];
                for (int i = 0; i < length; i++) {
                    dest[i] = bytes[i];
                }
                return str(dest, charset);
            }
        } else if (obj instanceof ByteBuffer) {
            return str((ByteBuffer) obj, charset);
        }
        return obj.toString();
    }

    /**
     * 按指定编码名称解码字节数组。
     *
     * @param bytes 待解码的字节数组
     * @param charset 字符集名称，空值使用系统默认字符集
     * @return 解码文本，输入为 null 时返回 null
     */
    public static String str(byte[] bytes, String charset) {
        return str(bytes, StringUtils.isEmpty(charset) ? Charset.defaultCharset() : Charset.forName(charset));
    }

    /**
     * 使用指定字符集将字节数组解码为文本。
     *
     * @param data 待解码的字节数组
     * @param charset 字符集，为 null 时使用系统默认字符集
     * @return 解码文本，输入为 null 时返回 null
     */
    public static String str(byte[] data, Charset charset) {
        if (data == null) {
            return null;
        }

        if (null == charset) {
            return new String(data);
        }
        return new String(data, charset);
    }

    /**
     * 从缓冲区当前位置开始解码剩余字节。
     *
     * @param data 待解码的字节缓冲区
     * @param charset 解码使用的字符集
     * @return 缓冲区剩余内容对应的文本
     */
    public static String str(ByteBuffer data, String charset) {
        if (data == null) {
            return null;
        }

        return str(data, Charset.forName(charset));
    }

    /**
     * 从缓冲区当前位置开始解码剩余字节。
     *
     * @param data 待解码的字节缓冲区
     * @param charset 解码使用的字符集
     * @return 缓冲区剩余内容对应的文本
     */
    public static String str(ByteBuffer data, Charset charset) {
        if (null == charset) {
            charset = Charset.defaultCharset();
        }
        return charset.decode(data).toString();
    }

    // ----------------------------------------------------------------------- 全角半角转换

    /**
     * 将文本中的半角字符转换为全角字符。
     *
     * @param input 待转换文本
     * @return 转换后的全角文本
     */
    public static String toSBC(String input) {
        return toSBC(input, null);
    }

    /**
     * 将半角字符转换为全角字符，保留指定的例外字符。
     *
     * @param input 待转换文本
     * @param notConvertSet 无需转换的字符集合
     * @return 应用例外规则后的全角文本
     */
    public static String toSBC(String input, Set<Character> notConvertSet) {
        char[] c = input.toCharArray();
        for (int i = 0; i < c.length; i++) {
            if (null != notConvertSet && notConvertSet.contains(c[i])) {
                // 跳过不替换的字符
                continue;
            }

            if (c[i] == ' ') {
                c[i] = '\u3000';
            } else if (c[i] < '\177') {
                c[i] = (char) (c[i] + 65248);

            }
        }
        return new String(c);
    }

    /**
     * 将文本中的全角字符转换为半角字符。
     *
     * @param input 待转换文本
     * @return 转换后的半角文本
     */
    public static String toDBC(String input) {
        return toDBC(input, null);
    }

    /**
     * 将全角字符转换为半角字符，保留指定的例外字符。
     *
     * @param text 待转换文本
     * @param notConvertSet 无需转换的字符集合
     * @return 应用例外规则后的半角文本
     */
    public static String toDBC(String text, Set<Character> notConvertSet) {
        char[] c = text.toCharArray();
        for (int i = 0; i < c.length; i++) {
            if (null != notConvertSet && notConvertSet.contains(c[i])) {
                // 跳过不替换的字符
                continue;
            }

            if (c[i] == '\u3000') {
                c[i] = ' ';
            } else if (c[i] > '\uFF00' && c[i] < '\uFF5F') {
                c[i] = (char) (c[i] - 65248);
            }
        }
        return new String(c);
    }

    /**
     * 将数值金额转换为中文大写金额并合并多余的零。
     *
     * @param n 待转换的金额
     * @return 以中文大写表示的金额
     */
    public static String digitUppercase(double n) {
        String[] fraction = {"角", "分"};
        String[] digit = {"零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖"};
        String[][] unit = {{"元", "万", "亿"}, {"", "拾", "佰", "仟"}};

        String head = n < 0 ? "负" : "";
        n = Math.abs(n);

        String s = "";
        for (int i = 0; i < fraction.length; i++) {
            // 优化double计算精度丢失问题
            BigDecimal nNum = new BigDecimal(n);
            BigDecimal decimal = new BigDecimal(10);
            BigDecimal scale = nNum.multiply(decimal).setScale(2, RoundingMode.HALF_EVEN);
            double d = scale.doubleValue();
            s += (digit[(int) (Math.floor(d * Math.pow(10, i)) % 10)] + fraction[i]).replaceAll("(零.)+", "");
        }
        if (s.length() < 1) {
            s = "整";
        }
        int integerPart = (int) Math.floor(n);

        for (int i = 0; i < unit[0].length && integerPart > 0; i++) {
            String p = "";
            for (int j = 0; j < unit[1].length && n > 0; j++) {
                p = digit[integerPart % 10] + unit[1][j] + p;
                integerPart = integerPart / 10;
            }
            s = p.replaceAll("(零.)*零$", "").replaceAll("^$", "零") + unit[0][i] + s;
        }
        return head + s.replaceAll("(零.)*零元", "元").replaceFirst("(零.)+", "").replaceAll("(零.)+", "零").replaceAll("^整$", "零元整");
    }
}
