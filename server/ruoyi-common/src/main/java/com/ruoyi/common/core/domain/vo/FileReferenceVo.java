package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 引用该文件的业务记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileReferenceVo {
    /**
     * 引用文件的业务类型
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.FileBusinessType
     */
    private String businessType;
    /**
     * 引用文件的业务记录编号
     *
     * @required
     * @NotNull
     */
    private String businessId;
    /**
     * 引用文件的业务记录名称
     *
     * @required
     * @NotNull
     */
    private String businessName;
}
