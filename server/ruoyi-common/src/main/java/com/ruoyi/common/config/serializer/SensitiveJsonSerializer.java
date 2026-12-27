package com.ruoyi.common.config.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import com.ruoyi.common.annotation.Sensitive;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.DesensitizedType;
import com.ruoyi.common.utils.SecurityUtils;

import java.io.IOException;
import java.util.Objects;

/**
 * 数据脱敏序列化过滤
 *
 * @author ruoyi
 */
public class SensitiveJsonSerializer extends JsonSerializer<String> implements ContextualSerializer {
    /**
     * 当前属性使用的脱敏规则。
     *
     * @see com.ruoyi.common.enums.DesensitizedType
     */
    private DesensitizedType desensitizedType;

    /**
     * 按当前用户权限对敏感字符串脱敏后写入 JSON。
     *
     * @param value 待输出的字符串
     * @param gen JSON 输出器
     * @param serializers 当前序列化上下文
     * @throws IOException 向 JSON 输出流写入属性值失败时
     */
    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (desensitization()) {
            gen.writeString(desensitizedType.desensitizer().apply(value));
        } else {
            gen.writeString(value);
        }
    }

    /**
     * 为标有 Sensitive 的字符串属性选择脱敏策略，其他属性使用默认序列化器。
     *
     * @param prov 序列化器提供者
     * @param property 当前待序列化的属性
     * @return 适用于该属性的序列化器
     * @throws JsonMappingException 无法为当前属性确定适用的序列化器时
     */
    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property)
            throws JsonMappingException {
        Sensitive annotation = property.getAnnotation(Sensitive.class);
        if (Objects.nonNull(annotation) && Objects.equals(String.class, property.getType().getRawClass())) {
            this.desensitizedType = annotation.desensitizedType();
            return this;
        }
        return prov.findValueSerializer(property.getType(), property);
    }

    /**
     * 判断当前会话是否需要隐藏敏感字段原值。
     *
     * @return 非管理员或无法确定登录身份时为 true
     */
    private boolean desensitization() {
        try {
            LoginUser securityUser = SecurityUtils.getLoginUser();
            // 管理员不脱敏
            return !securityUser.getUser().isAdmin();
        } catch (Exception e) {
            return true;
        }
    }
}
