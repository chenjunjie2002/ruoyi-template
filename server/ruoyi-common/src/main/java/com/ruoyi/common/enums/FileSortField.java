package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 文件资源列表支持的排序字段。 */
@Getter
@AllArgsConstructor
public enum FileSortField implements IEnums<String, String> {
    /** 文件名（fileName） */
    NAME("文件名", "fileName"),
    /** 文件大小（fileSize） */
    SIZE("文件大小", "fileSize"),
    /** 上传时间（uploadTime） */
    UPLOAD_TIME("上传时间", "uploadTime"),
    /** 移入回收站时间（trashTime） */
    TRASH_TIME("移入回收站时间", "trashTime"),
    /** 扩展名（extension） */
    EXTENSION("扩展名", "extension"),
    /** 上传人账号（ownerName） */
    OWNER_NAME("上传人账号", "ownerName"),
    /** 引用次数（referenceCount） */
    REFERENCE_COUNT("引用次数", "referenceCount");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 文件查询的 sort 参数 */
    private final String value;
}
