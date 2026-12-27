package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/**
 * 文件资源
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_file_resource`")
public class SysFileResource extends BaseEntity {
    /**
     * 文件编号
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "文件编号最大长度要小于 32")
    private String id;

    /**
     * 存储空间标识
     */
    @TableField(value = "`bucket_name`")
    @Size(max = 128, message = "存储空间标识最大长度要小于 128")
    @NotBlank(message = "存储空间标识不能为空")
    private String bucketName;

    /**
     * 对象键
     */
    @TableField(value = "`object_key`")
    @Size(max = 512, message = "对象键最大长度要小于 512")
    @NotBlank(message = "对象键不能为空")
    private String objectKey;

    /**
     * 文件名称
     */
    @TableField(value = "`file_name`")
    @Size(max = 255, message = "文件名称最大长度要小于 255")
    @NotBlank(message = "文件名称不能为空")
    private String fileName;

    /**
     * 文件格式
     */
    @TableField(value = "`extension`")
    @Size(max = 16, message = "文件格式最大长度要小于 16")
    @NotBlank(message = "文件格式不能为空")
    private String extension;

    /**
     * 文件大小（字节）
     */
    @TableField(value = "`file_size`")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long fileSize;

    /**
     * 上传人编号，关联 sys_user.id
     */
    @TableField(value = "`sys_user_id`")
    @Size(max = 32, message = "上传人编号，关联 sys_user.id最大长度要小于 32")
    @NotBlank(message = "上传人编号，关联 sys_user.id不能为空")
    private String sysUserId;

    /**
     * 文件上传来源
     *
     * @see com.ruoyi.common.enums.FileSource
     */
    @TableField(value = "`source_key`")
    @Size(max = 24, message = "来源功能最大长度要小于 24")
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

    /** 文件编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 存储空间标识对应的数据库列名 */
    public static final String COL_BUCKET_NAME = "bucket_name";
    /** 对象键对应的数据库列名 */
    public static final String COL_OBJECT_KEY = "object_key";
    /** 文件名称对应的数据库列名 */
    public static final String COL_FILE_NAME = "file_name";
    /** 文件格式对应的数据库列名 */
    public static final String COL_EXTENSION = "extension";
    /** 文件大小对应的数据库列名 */
    public static final String COL_FILE_SIZE = "file_size";
    /** 上传人编号对应的数据库列名 */
    public static final String COL_SYS_USER_ID = "sys_user_id";
    /** 来源功能对应的数据库列名 */
    public static final String COL_SOURCE_KEY = "source_key";
    /** 上传时间对应的数据库列名 */
    public static final String COL_UPLOAD_TIME = "upload_time";
    /** 移入回收站时间对应的数据库列名 */
    public static final String COL_TRASH_TIME = "trash_time";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
}