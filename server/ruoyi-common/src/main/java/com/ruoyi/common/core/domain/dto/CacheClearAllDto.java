package com.ruoyi.common.core.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/** 清空当前 Redis 数据库的缓存的空请求体，提交 JSON 对象 {}。 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
public class CacheClearAllDto {
}
