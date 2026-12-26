package com.ruoyi.common.core.domain.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 对外分页从第一页开始，不允许负数绕过分页查询。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class BasePageDto {
    /**
     * 当前页码
     */
    @Positive
    @Max(Integer.MAX_VALUE)
    private long pageNum = 1;

    /**
     * 每页条数
     */
    @Positive
    @Max(1000)
    private long pageSize = 10;

    public <T> Page<T> toPage() {
        return new Page<>(pageNum, pageSize);
    }
}
