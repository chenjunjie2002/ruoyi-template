package com.ruoyi.common.core.domain.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 对外分页从第一页开始，不允许负数绕过分页查询。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class BasePageDto {
    /** 请求页码，从 1 开始，默认 1 */
    @Positive
    @Max(Integer.MAX_VALUE)
    private long pageNum = 1;

    /** 每页条数，默认 10，范围 1 至 1000，部分接口另有限制 */
    @Positive
    @Max(1000)
    private long pageSize = 10;

    /**
     * 按请求页码和每页条数创建数据库分页对象。
     *
     * @param <T> 查询记录类型
     * @return 等待查询填充的分页对象
     */
    public <T> Page<T> toPage() {
        return new Page<T>(pageNum, pageSize);
    }
}
