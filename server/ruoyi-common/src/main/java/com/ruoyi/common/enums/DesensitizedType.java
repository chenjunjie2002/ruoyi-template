package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import com.ruoyi.common.utils.DesensitizedUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 脱敏类型
 *
 * @author ruoyi
 */
@AllArgsConstructor
public enum DesensitizedType implements IEnums<String, String> {
    /**
     * 姓名，第2位星号替换
     */
    USERNAME("姓名", (String s) -> s.replaceAll("(\\S)\\S(\\S*)", "$1*$2")),

    /**
     * 密码，全部字符都用*代替
     */
    PASSWORD("密码", DesensitizedUtil::password),

    /**
     * 身份证，中间10位星号替换
     */
    ID_CARD("身份证", (String s) -> s.replaceAll("(\\d{4})\\d{10}(\\d{3}[Xx]|\\d{4})", "$1** **** ****$2")),

    /**
     * 手机号，中间4位星号替换
     */
    PHONE("手机号", (String s) -> s.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2")),

    /**
     * 电子邮箱，仅显示第一个字母和@后面的地址显示，其他星号替换
     */
    EMAIL("电子邮箱", (String s) -> s.replaceAll("(^.)[^@]*(@.*$)", "$1****$2")),

    /**
     * 银行卡号，保留最后4位，其他星号替换
     */
    BANK_CARD("银行卡号", (String s) -> s.replaceAll("\\d{15}(\\d{3})", "**** **** **** **** $1")),

    /**
     * 车牌号码，包含普通车辆、新能源车辆
     */
    CAR_LICENSE("车牌号码", DesensitizedUtil::carLicense);

    /** 枚举项的中文显示名称 */
    @Getter
    private final String label;
    /** 按当前类型隐藏敏感内容的转换函数 */
    @Getter
    @Accessors(fluent = true)
    private final Function<String, String> desensitizer;

    /**
     * 读取脱敏规则的标识。
     *
     * @return 当前脱敏类型的枚举名称
     */
    @Override
    public String getValue() {
        return name();
    }
}
