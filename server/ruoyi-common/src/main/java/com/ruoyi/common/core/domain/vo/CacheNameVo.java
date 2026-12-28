package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 缓存分组前缀和用途。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CacheNameVo {
    /**
     * 缓存分组的键名前缀，保留末尾的冒号
     *
     * @required
     * @NotNull
     */
    private String cacheName;
    /**
     * 缓存分组的业务用途
     *
     * @required
     * @NotNull
     */
    private String remark;
}
