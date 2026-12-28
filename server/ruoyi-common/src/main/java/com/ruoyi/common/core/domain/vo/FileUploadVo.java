package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.ArrayList;
import java.util.List;

/** 一次上传所需的地址、对象键和存储凭据。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class FileUploadVo {
    /**
     * 实际接收文件的上传地址
     *
     * @required
     * @NotNull
     */
    private String host;

    /**
     * 公开文件的访问地址，资源中心的私有文件为空
     *
     * @required
     * @Nullable
     */
    private String url;

    /**
     * 服务端生成的存储对象键，上传成功后用于业务关联
     *
     * @required
     * @NotNull
     */
    private String key;

    /**
     * 本地上传票据，与文件内容一起提交到 host
     *
     * @required
     * @Nullable
     */
    private String ticket;

    /**
     * 仅上传任务提供的探测地址，重试前用于确认文件大小
     *
     * @required
     * @Nullable
     */
    private String probeUrl;

    /**
     * 本地存储的文件探测票据，提交给探测接口的 ticket 字段
     *
     * @required
     * @Nullable
     */
    private String probeTicket;

    /**
     * 存储服务接收上传成功时应返回的 HTTP 状态码
     *
     * @required
     * @NotNull
     */
    private int successActionStatus;

    /**
     * 云存储直传表单的签名字段，逐项添加后再追加 file
     *
     * @required
     * @NotNull
     */
    private List<FormField> fields = new ArrayList<FormField>();

    /**
     * 依次追加直传时需要提交的签名表单项。
     *
     * @param name 表单字段名
     * @param value 存储服务要求的字段值
     * @return 追加字段后的当前上传凭据
     */
    public FileUploadVo field(String name, String value) {
        fields.add(new FormField(name, value));
        return this;
    }

    /** 云存储直传表单中的一个签名字段。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class FormField {
        /**
         * 签名表单字段名
         *
         * @required
         * @NotNull
         */
        private String name;
        /**
         * 签名表单字段值，按原值提交
         *
         * @required
         * @NotNull
         */
        private String value;
    }
}
