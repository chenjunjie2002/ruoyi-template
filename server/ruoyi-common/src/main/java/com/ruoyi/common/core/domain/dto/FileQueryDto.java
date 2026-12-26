package com.ruoyi.common.core.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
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

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class FileQueryDto extends BasePageDto {
    @Override
    @Max(FileConstants.MAX_SELECTION)
    public long getPageSize() {
        return super.getPageSize();
    }

    @Pattern(regexp = FileConstants.SCOPE_PATTERN)
    private String scope;
    /** 上传任务按签名时的原始信息定位，文件重命名不影响该关联。 */
    @Pattern(regexp = FileConstants.UPLOAD_ID_PATTERN)
    private String uploadId;
    @Pattern(regexp = FileConstants.FILE_NAME_PATTERN)
    @Size(max = Constants.FILE_NAME_MAX_LENGTH)
    private String uploadName;
    @Positive
    @Max(Constants.FILE_MAX_BYTES)
    private Long uploadSize;
    @Size(max = 32)
    private String fileId;
    @Size(max = 255)
    private String fileName;
    @Size(max = 16)
    private String extension;
    @PositiveOrZero
    private Long fileSize;
    private String ownerId;
    @Size(max = 64)
    private String ownerName;
    @Pattern(regexp = FileConstants.SOURCE_PATTERN)
    private String sourceKey;
    @PositiveOrZero
    private Integer referenceCount;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginUploadTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endUploadTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTrashTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTrashTime;
    @Pattern(regexp = "fileName|fileSize|uploadTime|trashTime|extension|ownerName|referenceCount")
    private String sort;
    @Pattern(regexp = "asc|desc")
    private String order;
}
