package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 字典类型列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictTypeListVo {
    /** 记录版本号，修改时原样提交 */
    private Integer version;
    /** 字典类型编号 */
    private String dictId;
    /** 字典名称 */
    private String dictName;
    /** 字典类型标识，例如 sys_user_sex */
    private String dictType;
    /**
     * 字典类型状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 创建人账号 */
    private String createBy;
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /** 最后修改人账号 */
    private String updateBy;
    /** 最后修改时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    /** 备注 */
    private String remark;
}
