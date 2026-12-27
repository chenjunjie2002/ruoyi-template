package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.Instant;
import java.util.List;

/** 存储服务按游标返回的一批对象及续查位置。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FilePagePojo {
    /** 本批列出的存储对象 */
    private List<Entry> objects;
    /** 列举下一批对象的游标，末批为空 */
    private String next;

    /** 存储目录中的单个对象。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Entry {
        /** 存储对象的完整键名 */
        private String key;
        /** 存储对象大小（字节） */
        private long size;
        /** 对象最后修改时刻 */
        private Instant modified;
        /** 文件的 MIME 类型 */
        private String contentType;
    }
}
