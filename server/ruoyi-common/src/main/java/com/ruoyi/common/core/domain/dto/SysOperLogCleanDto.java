package com.ruoyi.common.core.domain.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/** 清理全部可删除的操作日志的空请求体，提交 JSON 对象 {}。 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
public class SysOperLogCleanDto {
}
