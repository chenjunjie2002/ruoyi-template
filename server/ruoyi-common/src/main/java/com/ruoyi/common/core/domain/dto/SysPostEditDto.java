package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改岗位。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysPostEditDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 岗位编号 */
    @NotBlank(message = "岗位编号不能为空")
    private String postId;
    /** 岗位编码 */
    @NotBlank(message = "岗位编码不能为空")
    @Size(min = 0, max = 64, message = "岗位编码长度不能超过64个字符")
    private String postCode;
    /** 岗位名称 */
    @NotBlank(message = "岗位名称不能为空")
    @Size(min = 0, max = 50, message = "岗位名称长度不能超过50个字符")
    private String postName;
    /** 岗位显示顺序，值越小越靠前 */
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer postSort;
    /**
     * 岗位状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;
    /** 备注 */
    private String remark;
}
