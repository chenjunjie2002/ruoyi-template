package com.ruoyi.framework.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.filter.Filter;
import com.ruoyi.common.constant.Constants;
import lombok.AllArgsConstructor;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.nio.charset.Charset;

/**
 * 使用 Fastjson2 在 Redis 字节数据与 Java 对象之间转换。
 *
 * @param <T> 从缓存中反序列化的目标类型
 * @author ruoyi
 */
@AllArgsConstructor
public class FastJson2JsonRedisSerializer<T> implements RedisSerializer<T> {
    /** 缓存 JSON 文本使用的 UTF-8 字符集。 */
    public static final Charset DEFAULT_CHARSET = Charset.forName("UTF-8");

    /** 限定可自动还原类型的反序列化过滤器。 */
    static final Filter AUTO_TYPE_FILTER = JSONReader.autoTypeFilter(Constants.JSON_WHITELIST_STR);

    /** 从缓存字节还原对象时使用的目标类型。 */
    private Class<T> clazz;

    /**
     * 将缓存值连同类型信息编码为 UTF-8 JSON。
     *
     * @param t 待保存的缓存值
     * @return 序列化字节，输入为 null 时返回空数组
     * @throws SerializationException 将对象编码为缓存字节失败时
     */
    @Override
    public byte[] serialize(T t) throws SerializationException {
        if (t == null) {
            return new byte[0];
        }
        return JSON.toJSONString(t, JSONWriter.Feature.WriteClassName).getBytes(DEFAULT_CHARSET);
    }

    /**
     * 使用允许的类型和目标类型读取 Redis 中的 JSON。
     *
     * @param bytes 缓存中的 UTF-8 字节
     * @return 还原的对象，输入为空时为 null
     * @throws SerializationException 将缓存字节还原为目标对象失败时
     */
    @Override
    public T deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length <= 0) {
            return null;
        }
        String str = new String(bytes, DEFAULT_CHARSET);

        return JSON.parseObject(str, clazz, AUTO_TYPE_FILTER);
    }
}
