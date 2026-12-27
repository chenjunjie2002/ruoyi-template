package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 菜单批量排序。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysMenuSortDto {
    /** 待调整顺序的菜单编号列表 */
    @NotEmpty
    private String[] menuIds;
    /** 显示顺序数组，每项为非负整数的字符串，与编号数组顺序一致 */
    @NotEmpty
    private String[] orderNums;
    /** 读取各条记录时的版本号，与编号数组顺序一致 */
    @NotEmpty
    private Integer[] versions;
}
