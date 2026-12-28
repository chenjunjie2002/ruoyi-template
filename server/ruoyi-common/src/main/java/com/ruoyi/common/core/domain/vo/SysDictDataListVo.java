package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 字典数据列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictDataListVo {
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
    /**
     * 字典项编号
     *
     * @required
     * @NotNull
     */
    private String dictCode;
    /**
     * 字典项显示顺序，值越小越靠前
     *
     * @required
     * @Nullable
     */
    private Long dictSort;
    /**
     * 字典标签，用于显示
     *
     * @required
     * @Nullable
     */
    private String dictLabel;
    /**
     * 字典键值，用于业务取值
     *
     * @required
     * @Nullable
     */
    private String dictValue;
    /**
     * 字典类型标识，例如 sys_user_sex
     *
     * @required
     * @Nullable
     */
    private String dictType;
    /**
     * 自定义 CSS 类名
     *
     * @required
     * @Nullable
     */
    private String cssClass;
    /**
     * 字典标签的列表显示样式
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.DictListClass
     */
    private String listClass;
    /**
     * 是否为默认字典项
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.YesNo
     */
    private String isDefault;
    /**
     * 字典项状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /**
     * 创建人账号
     *
     * @required
     * @NotNull
     */
    private String createBy;
    /**
     * 创建时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 最后修改人账号
     *
     * @required
     * @NotNull
     */
    private String updateBy;
    /**
     * 最后修改时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /**
     * 备注
     *
     * @required
     * @Nullable
     */
    private String remark;
}
