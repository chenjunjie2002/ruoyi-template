package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 登录令牌。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLoginVo {
    /**
     * 登录令牌，后续请求以 Bearer 方式放入 Authorization 头
     *
     * @required
     * @NotNull
     */
    private String token;
}
