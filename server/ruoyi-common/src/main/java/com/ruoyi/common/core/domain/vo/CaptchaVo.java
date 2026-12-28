package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 图形验证码。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CaptchaVo {
    /**
     * 是否开启图形验证码，关闭时无需提交 code 和 uuid
     *
     * @required
     * @NotNull
     */
    private boolean captchaEnabled;
    /**
     * 本张图片的校验标识，开启验证码时随答案一起提交
     *
     * @required
     * @Nullable
     */
    private String uuid;
    /**
     * Base64 编码的验证码图片，关闭验证码时为空
     *
     * @required
     * @Nullable
     */
    private String img;
}
