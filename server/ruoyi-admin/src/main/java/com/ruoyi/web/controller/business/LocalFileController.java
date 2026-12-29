package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.LocalFileProbeDto;
import com.ruoyi.common.core.domain.dto.LocalFileReadDto;
import com.ruoyi.common.core.domain.dto.LocalFileUploadDto;
import com.ruoyi.framework.web.service.LocalFileStorage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * 本地文件传输
 * 仅在 storage.type 为 local 时启用，上传、探测和读取分别校验各自的短期票据。
 */
@RestController
@Anonymous
@RequiredArgsConstructor
@ConditionalOnProperty(name = "storage.type", havingValue = "local")
@RequestMapping(FileConstants.LOCAL_API)
public class LocalFileController {
    private final LocalFileStorage storage;

    /**
     * 上传文件到本地存储
     * 将上传凭据中的 ticket 与 Base64 文件内容一起提交。成功返回 204，对象已存在返回 409。
     *
     * @param request 上传票据与文件内容
     * @param response 写入上传结果的 HTTP 状态码
     * @throws IOException 将文件写入本地存储失败
     */
    @PostMapping("/upload")
    public void upload(@Valid @RequestBody LocalFileUploadDto request, HttpServletResponse response) throws IOException {
        storage.upload(request.getTicket(), request.getFile(), response);
    }

    /**
     * 探测本地文件大小
     * 用 probeTicket 判断重试前文件是否已写入。文件不存在返回 HTTP 404，票据失效返回 403。
     *
     * @param request 探测票据，填入 ticket 字段
     * @param response 设置文件不存在或票据失效时的 HTTP 状态码
     * @return 探测成功时返回文件字节数，HTTP 403 或 404 时 data 为 null
     * @throws IOException 读取文件大小失败
     */
    @PostMapping("/probe")
    public R<Long> probe(@Valid @RequestBody LocalFileProbeDto request, HttpServletResponse response) throws IOException {
        return storage.probe(request.getTicket(), response);
    }

    /**
     * 读取本地文件
     * 提交访问链接附带的读取票据。有效范围返回 HTTP 206，非法范围返回 416。
     *
     * @param request 文件读取票据
     * @param range 可选的 Range 请求头，例如 bytes=0-1023
     * @param response 输出完整文件或指定字节范围的内容
     * @throws IOException 读取本地文件或输出内容失败
     */
    @PostMapping("/read")
    public void read(@Valid @RequestBody LocalFileReadDto request,
                     @RequestHeader(value = HttpHeaders.RANGE, required = false) String range,
                     HttpServletResponse response) throws IOException {
        storage.read(request.getTicket(), range, response);
    }
}
