package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileUploadVo {
    private String host;

    private String url;

    private String key;

    private String ticket;

    private String probeUrl;

    private String probeTicket;

    private int successActionStatus;

    private List<FormField> fields = new ArrayList<FormField>();

    public FileUploadVo field(String name, String value) {
        fields.add(new FormField(name, value));
        return this;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class FormField {
        private String name;
        private String value;
    }
}
