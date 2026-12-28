package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 系统参数列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysConfigListVo {
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
    /**
     * 系统参数编号
     *
     * @required
     * @NotNull
     */
    private String configId;
    /**
     * 参数名称
     *
     * @required
     * @Nullable
     */
    private String configName;
    /**
     * 参数键名
     *
     * @required
     * @Nullable
     */
    private String configKey;
    /**
     * 参数键值
     *
     * @required
     * @Nullable
     */
    private String configValue;
    /**
     * 是否为系统内置参数
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.YesNo
     */
    private String configType;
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
