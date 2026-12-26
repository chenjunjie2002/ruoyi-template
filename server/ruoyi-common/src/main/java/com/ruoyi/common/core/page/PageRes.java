package com.ruoyi.common.core.page;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.R;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;
import java.util.function.Function;

/**
 * 分页结果，转换行数据时保留数据库返回的完整分页信息。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class PageRes<T> {
    /**
     * 当前页码
     */
    private long pageNum;
    /**
     * 每页条数
     */
    private long pageSize;
    /**
     * 总记录数
     */
    private long total;
    /**
     * 总页数
     */
    private long pages;
    /**
     * 当前页数据
     */
    private List<T> data;
    private Integer code;
    private String message;

    public static <T> PageRes<T> from(IPage<T> page) {
        return new PageRes<>(page.getCurrent(), page.getSize(), page.getTotal(), page.getPages(),
                page.getRecords(), R.SUCCESS, "查询成功");
    }

    public static <S, T> PageRes<T> from(IPage<S> page, Function<? super S, T> converter) {
        return new PageRes<>(page.getCurrent(), page.getSize(), page.getTotal(), page.getPages(),
                page.getRecords().stream().map(converter).toList(), R.SUCCESS, "查询成功");
    }
}
