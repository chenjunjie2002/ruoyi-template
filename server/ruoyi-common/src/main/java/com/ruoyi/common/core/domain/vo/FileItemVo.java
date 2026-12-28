package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 文件资源列表中的文件及可管理状态。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileItemVo {
    /**
     * 文件资源编号
     *
     * @required
     * @NotNull
     */
    private String fileId;
    /**
     * 文件名称，含扩展名
     *
     * @required
     * @NotNull
     */
    private String fileName;
    /**
     * 文件扩展名，不含点号
     *
     * @required
     * @NotNull
     */
    private String extension;
    /**
     * 文件大小（字节）
     *
     * @required
     * @Nullable
     */
    private Long fileSize;
    /**
     * 上传人用户编号
     *
     * @required
     * @NotNull
     */
    private String ownerId;
    /**
     * 上传人账号
     *
     * @required
     * @Nullable
     */
    private String ownerName;
    /**
     * 文件上传来源
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.FileSource
     */
    private String sourceKey;
    /**
     * 文件被业务记录引用的次数
     *
     * @required
     * @NotNull
     */
    private int referenceCount;
    /**
     * 文件上传时间
     *
     * @required
     * @Nullable
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime uploadTime;
    /**
     * 移入回收站的时间，正常文件为空
     *
     * @required
     * @Nullable
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime trashTime;
    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private int version;
    /**
     * 当前账号是否有权管理此文件
     *
     * @required
     * @NotNull
     */
    private boolean manageable;
}
