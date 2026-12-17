package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 文件引用
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_file_reference`")
public class SysFileReference extends BaseEntity implements Serializable {
    /**
     * 引用编号
     */
    @TableId(value = "reference_id", type = IdType.ASSIGN_ID)
    @Size(max = 32,message = "引用编号最大长度要小于 32")
    @NotBlank(message = "引用编号不能为空")
    private String referenceId;

    /**
     * 文件编号
     */
    @TableField(value = "`file_id`")
    @Size(max = 32,message = "文件编号最大长度要小于 32")
    @NotBlank(message = "文件编号不能为空")
    private String fileId;

    /**
     * 业务类型
     */
    @TableField(value = "`business_type`")
    @Size(max = 24,message = "业务类型最大长度要小于 24")
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 业务编号
     */
    @TableField(value = "`business_id`")
    @Size(max = 32,message = "业务编号最大长度要小于 32")
    @NotBlank(message = "业务编号不能为空")
    private String businessId;

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField(value = "`version`")
    @NotNull(message = "乐观锁版本号不能为null")
    private Integer version;

    public static final String COL_REFERENCE_ID = "reference_id";

    public static final String COL_FILE_ID = "file_id";

    public static final String COL_BUSINESS_TYPE = "business_type";

    public static final String COL_BUSINESS_ID = "business_id";

    public static final String COL_VERSION = "version";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_REMARK = "remark";
}