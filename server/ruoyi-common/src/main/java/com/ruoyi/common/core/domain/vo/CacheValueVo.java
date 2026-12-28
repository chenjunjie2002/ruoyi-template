package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 缓存分组、展示键名与字符串内容。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CacheValueVo {
    /**
     * 展示用分组名，已移除末尾的冒号
     *
     * @required
     * @NotNull
     */
    private String cacheName;
    /**
     * 展示用键名，已去掉分组前缀
     *
     * @required
     * @NotNull
     */
    private String cacheKey;
    /**
     * 缓存中的字符串值，键已失效时为空
     *
     * @required
     * @Nullable
     */
    private String cacheValue;
}
