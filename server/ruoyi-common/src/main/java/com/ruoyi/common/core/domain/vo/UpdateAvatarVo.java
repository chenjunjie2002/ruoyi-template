package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 新头像的访问地址。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class UpdateAvatarVo {
    /**
     * 保存成功后的头像访问地址
     *
     * @required
     * @NotNull
     */
    private String url;
}
