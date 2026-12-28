package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 本批文件目录同步结果及续查游标。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileSyncVo {
    /**
     * 当前存储服务是否已配置
     *
     * @required
     * @NotNull
     */
    private boolean configured;
    /**
     * 获取下一批文件的游标，为空表示没有下一批
     *
     * @required
     * @Nullable
     */
    private String continuationToken;
}
