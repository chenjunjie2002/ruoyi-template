package com.ruoyi.framework.config;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.dto.LocalFileUploadDto;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import org.apache.commons.io.input.BoundedInputStream;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;

/** JSON 文件在解码前限制请求流大小，解码后的实际文件大小由 DTO 校验。 */
@ControllerAdvice
public class FileRequestBodyAdvice extends RequestBodyAdviceAdapter {
    /**
     * 识别需要在 Base64 解码前限制请求大小的本地上传和用户导入接口。
     *
     * @param parameter 控制器参数
     * @param targetType 请求体目标类型
     * @param converterType 负责读取正文的转换器类型
     * @return 目标类型为文件上传或用户导入请求时为 true
     */
    @Override
    public boolean supports(MethodParameter parameter, Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return targetType == LocalFileUploadDto.class || targetType == SysUserImportDto.class;
    }

    /**
     * 先检查声明长度，再限制实际读取字节数，覆盖无长度头的请求。
     *
     * @param input 原始 HTTP 输入
     * @param parameter 控制器参数
     * @param targetType 待解码的请求类型
     * @param converterType 消息转换器类型
     * @return 带有读取上限的 HTTP 输入
     * @throws IOException 读取上传请求消息流失败时
     */
    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage input, MethodParameter parameter, Type targetType,
                                           Class<? extends HttpMessageConverter<?>> converterType) throws IOException {
        if (input.getHeaders().getContentLength() > FileConstants.MAX_FILE_BODY_BYTES) {
            throw tooLarge();
        }
        // 分块传输不一定包含 Content-Length，也必须有上限。
        BoundedInputStream.Builder builder = BoundedInputStream.builder();
        builder.setInputStream(input.getBody());
        builder.setMaxCount(FileConstants.MAX_FILE_BODY_BYTES);
        builder.setOnMaxCount((Long limit, Long count) -> {
            throw tooLarge();
        });
        BoundedInputStream stream = builder.get();
        return new HttpInputMessage() {
            /**
             * 向消息转换器提供受限的请求体流。
             *
             * @return 超过字节上限即拒绝继续读取的输入流
             */
            @Override
            public InputStream getBody() {
                return stream;
            }

            /**
             * 沿用原始请求头供消息转换器读取。
             *
             * @return 当前请求的全部 HTTP 头
             */
            @Override
            public HttpHeaders getHeaders() {
                return input.getHeaders();
            }
        };
    }

    /**
     * 构造文件请求体超过允许大小时的参数异常。
     *
     * @return 带客户端参数错误码的业务异常
     */
    private ServiceException tooLarge() {
        return new ServiceException("上传文件超过大小限制", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }
}
