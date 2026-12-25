package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FilePagePojo {
    private List<Entry> objects;
    private String next;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Entry {
        private String key;
        private long size;
        private Instant modified;
        private String contentType;
    }
}
