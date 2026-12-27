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
    @Override
    public boolean supports(MethodParameter parameter, Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return targetType == LocalFileUploadDto.class || targetType == SysUserImportDto.class;
    }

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
            @Override
            public InputStream getBody() {
                return stream;
            }

            @Override
            public HttpHeaders getHeaders() {
                return input.getHeaders();
            }
        };
    }

    private ServiceException tooLarge() {
        return new ServiceException("上传文件超过大小限制", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }
}
