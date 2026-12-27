package com.ruoyi.common.interf;

import com.fasterxml.jackson.annotation.JsonValue;

import java.io.Serializable;

/**
 * 区分接口序列化标签与数据库存储值的公共枚举契约。
 *
 * @param <J> 输出到 JSON 的标签类型
 * @param <E> 持久化到数据库的可序列化值类型
 */
public interface IEnums<J, E extends Serializable> extends com.baomidou.mybatisplus.annotation.IEnum<E> {

    /**
     * 取得枚举项在 JSON 中使用的展示值。
     *
     * @return 枚举标签
     */
    @JsonValue
    J getLabel();

    /**
     * 取得枚举项在业务处理时使用的值。
     *
     * @return 业务编码
     */
    E getValue();


}
