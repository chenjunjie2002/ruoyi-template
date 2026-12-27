package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 查询单个缓存值的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CacheValueDto {
    /** 缓存分组的键名前缀，保留末尾的冒号 */
    @NotBlank
    private String cacheName;
    /** 完整缓存键名，包括分组前缀 */
    @NotBlank
    private String cacheKey;
}
