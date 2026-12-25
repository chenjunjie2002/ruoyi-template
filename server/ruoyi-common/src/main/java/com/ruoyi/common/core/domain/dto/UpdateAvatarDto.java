package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class UpdateAvatarDto {
    @NotBlank
    @Size(max = Constants.FILE_AVATAR_KEY_MAX_LENGTH)
    @Pattern(regexp = Constants.FILE_AVATAR_KEY_PATTERN, message = "头像地址不正确")
    private String key;
}
