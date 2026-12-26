package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.FileConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileLinkDto {
    @NotEmpty
    @Size(max = FileConstants.MAX_SELECTION)
    private List<@NotBlank @Size(max = 32) String> fileIds;

    private boolean preview;
}
