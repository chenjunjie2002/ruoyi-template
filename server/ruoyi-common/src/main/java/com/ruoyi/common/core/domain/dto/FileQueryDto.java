package com.ruoyi.common.core.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.EnumCode;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.enums.FileScope;
import com.ruoyi.common.enums.FileSource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 文件资源分页筛选条件，每页最多 100 条。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class FileQueryDto extends BasePageDto {
    /**
     * 获取文件列表的每页条数，并对该接口单独限制分页大小。
     *
     * @return 每页文件数，最多 100 条
     */
    @Override
    @Max(FileConstants.MAX_SELECTION)
    public long getPageSize() {
        return super.getPageSize();
    }

    /**
     * 当前账号可见的文件范围
     *
     * @see com.ruoyi.common.enums.FileScope
     */
    @EnumCode(value = FileScope.class, message = "文件查询范围无效")
    private String scope;
    /** 32 位小写十六进制任务编号，须与 uploadName、uploadSize 同时提供 */
    @Pattern(regexp = FileConstants.UPLOAD_ID_PATTERN)
    private String uploadId;
    /** 任务签名时的原文件名，重命名后仍使用原名 */
    @Pattern(regexp = FileConstants.FILE_NAME_PATTERN)
    @Size(max = Constants.FILE_NAME_MAX_LENGTH)
    private String uploadName;
    /** 任务签名时的文件大小（字节） */
    @Positive
    @Max(Constants.FILE_MAX_BYTES)
    private Long uploadSize;
    /** 文件编号关键字，支持部分匹配 */
    @Size(max = 32)
    private String fileId;
    /** 文件名关键字，可包含扩展名 */
    @Size(max = 255)
    private String fileName;
    /** 扩展名关键字，无需输入点号 */
    @Size(max = 16)
    private String extension;
    /** 文件大小（字节） */
    @PositiveOrZero
    private Long fileSize;
    /** 上传人用户编号 */
    private String ownerId;
    /** 上传人账号关键字 */
    @Size(max = 64)
    private String ownerName;
    /**
     * 文件上传来源
     *
     * @see com.ruoyi.common.enums.FileSource
     */
    @EnumCode(value = FileSource.class, message = "文件上传来源无效")
    private String sourceKey;
    /** 文件被业务记录引用的次数 */
    @PositiveOrZero
    private Integer referenceCount;
    /** 文件上传起始时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginUploadTime;
    /** 文件上传截止时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endUploadTime;
    /** 移入回收站起始时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTrashTime;
    /** 移入回收站截止时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTrashTime;
    /**
     * 文件排序字段，默认按上传时间排序
     *
     * @see com.ruoyi.common.enums.FileSortField
     */
    @Pattern(regexp = "fileName|fileSize|uploadTime|trashTime|extension|ownerName|referenceCount")
    private String sort;
    /**
     * 文件排序方向，默认降序
     *
     * @see com.ruoyi.common.enums.FileSortDirection
     */
    @Pattern(regexp = "asc|desc")
    private String order;
}
