package com.ruoyi.common.core.page;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.enums.ErrorCodeEnums;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;
import java.util.function.Function;

/**
 * 分页查询结果，记录和分页统计均位于响应顶层。
 *
 * @param <T> 当前页单条记录的类型
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class PageRes<T> {
    /**
     * 当前页码
     *
     * @required
     * @NotNull
     */
    private long pageNum;
    /**
     * 每页条数
     *
     * @required
     * @NotNull
     */
    private long pageSize;
    /**
     * 总记录数
     *
     * @required
     * @NotNull
     */
    private long total;
    /**
     * 总页数
     *
     * @required
     * @NotNull
     */
    private long pages;
    /**
     * 当前页的记录列表，未命中时为空列表
     *
     * @required
     * @NotNull
     */
    private List<T> data;
    /**
     * 业务状态码，200 表示查询成功
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    private Integer code;
    /**
     * 分页查询提示信息
     *
     * @required
     * @NotNull
     */
    private String message;

    /**
     * 按查询结果构建分页响应，保留当前页的原始记录。
     *
     * @param <T> 响应中的记录类型
     * @param page 查询返回的分页对象
     * @return 含当前页数据、总记录数和总页数的成功响应
     */
    public static <T> PageRes<T> from(IPage<T> page) {
        return new PageRes<T>(page.getCurrent(), page.getSize(), page.getTotal(), page.getPages(),
                page.getRecords(), ErrorCodeEnums.SUCCESS.getValue(), "查询成功");
    }

    /**
     * 逐行转换当前页数据，保留原始分页统计。
     *
     * @param <S> 原始记录类型
     * @param <T> 响应中的记录类型
     * @param page 查询返回的分页对象
     * @param converter 将一条查询记录转换为响应对象的函数
     * @return 包含转换后记录的分页响应
     */
    public static <S, T> PageRes<T> from(IPage<S> page, Function<? super S, T> converter) {
        return new PageRes<T>(page.getCurrent(), page.getSize(), page.getTotal(), page.getPages(),
                page.getRecords().stream().map(converter).toList(), ErrorCodeEnums.SUCCESS.getValue(), "查询成功");
    }
}
