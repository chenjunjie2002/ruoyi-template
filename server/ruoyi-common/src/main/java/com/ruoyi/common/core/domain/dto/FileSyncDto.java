package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 同步一批文件目录的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileSyncDto {
    /** 上一批目录同步返回的游标，首次请求时省略 */
    @Size(max = 4096)
    private String continuationToken;
}
