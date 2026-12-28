package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 客户端检测服务更新时使用的后端版本。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SystemVersionVo {
    /**
     * 后端版本标识，优先使用构建时间的毫秒时间戳，缺失时使用配置版本
     *
     * @required
     * @NotNull
     */
    private String serverVersion;
}
