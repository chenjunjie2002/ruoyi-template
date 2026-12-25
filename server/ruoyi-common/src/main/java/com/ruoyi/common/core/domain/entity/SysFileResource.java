package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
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
 * 文件资源
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_file_resource`")
public class SysFileResource extends BaseEntity implements Serializable {
    /**
     * 文件编号
     */
    @TableId(value = "file_id", type = IdType.ASSIGN_ID)
    @Size(max = 32,message = "文件编号最大长度要小于 32")
    @NotBlank(message = "文件编号不能为空")
    private String fileId;

    /**
     * 存储空间标识
     */
    @TableField(value = "`bucket_name`")
    @Size(max = 128,message = "存储空间标识最大长度要小于 128")
    @NotBlank(message = "存储空间标识不能为空")
    private String bucketName;

    /**
     * 对象键
     */
    @TableField(value = "`object_key`")
    @Size(max = 512,message = "对象键最大长度要小于 512")
    @NotBlank(message = "对象键不能为空")
    private String objectKey;

    /**
     * 文件名称
     */
    @TableField(value = "`file_name`")
    @Size(max = 255,message = "文件名称最大长度要小于 255")
    @NotBlank(message = "文件名称不能为空")
    private String fileName;

    /**
     * 文件格式
     */
    @TableField(value = "`extension`")
    @Size(max = 16,message = "文件格式最大长度要小于 16")
    @NotBlank(message = "文件格式不能为空")
    private String extension;

    /**
     * 文件大小（字节）
     */
    @TableField(value = "`file_size`")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long fileSize;

    /**
     * 上传人编号
     */
    @TableField(value = "`owner_id`")
    @JsonSerialize(using = ToStringSerializer.class)
    @NotNull(message = "上传人编号不能为null")
    private String ownerId;

    /**
     * 来源功能
     */
    @TableField(value = "`source_key`")
    @Size(max = 24,message = "来源功能最大长度要小于 24")
    @NotBlank(message = "来源功能不能为空")
    private String sourceKey;

    /**
     * 上传时间
     */
    @TableField(value = "`upload_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime uploadTime;

    /**
     * 移入回收站时间
     */
    @TableField(value = "`trash_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime trashTime;

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField(value = "`version`")
    @NotNull(message = "乐观锁版本号不能为null")
    private Integer version;

    public static final String COL_FILE_ID = "file_id";

    public static final String COL_BUCKET_NAME = "bucket_name";

    public static final String COL_OBJECT_KEY = "object_key";

    public static final String COL_FILE_NAME = "file_name";

    public static final String COL_EXTENSION = "extension";

    public static final String COL_FILE_SIZE = "file_size";

    public static final String COL_OWNER_ID = "owner_id";

    public static final String COL_SOURCE_KEY = "source_key";

    public static final String COL_UPLOAD_TIME = "upload_time";

    public static final String COL_TRASH_TIME = "trash_time";

    public static final String COL_VERSION = "version";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_REMARK = "remark";
}