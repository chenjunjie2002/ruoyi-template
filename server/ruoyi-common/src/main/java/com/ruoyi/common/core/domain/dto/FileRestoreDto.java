package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.FileConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 从回收站恢复文件的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileRestoreDto {
    /** 文件资源编号列表，一次提交 1 至 100 项 */
    @NotEmpty
    @Size(max = FileConstants.MAX_SELECTION)
    private List<@NotBlank @Size(max = 32) String> fileIds;
}
