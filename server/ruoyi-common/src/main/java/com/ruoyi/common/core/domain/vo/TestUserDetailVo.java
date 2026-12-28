package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 演示用户详情。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class TestUserDetailVo {
    /**
     * 演示用户的整数编号
     *
     * @required
     * @NotNull
     */
    private Integer userId;
    /**
     * 演示用户名
     *
     * @required
     * @Nullable
     */
    private String username;
    /**
     * 手机号码
     *
     * @required
     * @Nullable
     */
    private String mobile;
}
