package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改字典数据。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictDataEditDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 字典项编号 */
    @NotBlank(message = "字典数据编号不能为空")
    private String dictCode;
    /** 字典项显示顺序，值越小越靠前 */
    @NotNull(message = "字典排序不能为空")
    @PositiveOrZero(message = "字典排序不能小于0")
    @Max(value = Integer.MAX_VALUE, message = "字典排序不能大于{value}")
    private Long dictSort;
    /** 字典标签，用于显示 */
    @NotBlank(message = "字典标签不能为空")
    @Size(min = 0, max = 100, message = "字典标签长度不能超过100个字符")
    private String dictLabel;
    /** 字典键值，用于业务取值 */
    @NotBlank(message = "字典键值不能为空")
    @Size(min = 0, max = 100, message = "字典键值长度不能超过100个字符")
    private String dictValue;
    /** 字典类型标识，例如 sys_user_sex */
    @NotBlank(message = "字典类型不能为空")
    @Size(min = 0, max = 100, message = "字典类型长度不能超过100个字符")
    private String dictType;
    /** 自定义 CSS 类名 */
    @Size(min = 0, max = 100, message = "样式属性长度不能超过100个字符")
    private String cssClass;
    /**
     * 字典标签的列表显示样式
     *
     * @see com.ruoyi.common.enums.DictListClass
     */
    private String listClass;
    /**
     * 是否为默认字典项
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    private String isDefault;
    /**
     * 字典项状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 备注 */
    private String remark;
}
