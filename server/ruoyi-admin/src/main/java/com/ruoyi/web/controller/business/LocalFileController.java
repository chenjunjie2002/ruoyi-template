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
 * 本地模式的二进制传输入口，读、写、重试探测各用独立短期票据。
 */
@RestController
@Anonymous
@RequiredArgsConstructor
@ConditionalOnProperty(name = "storage.type", havingValue = "local")
@RequestMapping(FileConstants.LOCAL_API)
public class LocalFileController {
    private final LocalFileStorage storage;

    @PostMapping("/upload")
    public void upload(@Valid @RequestBody LocalFileUploadDto request, HttpServletResponse response) throws IOException {
        storage.upload(request.getTicket(), request.getFile(), response);
    }

    @PostMapping("/probe")
    public R<Long> probe(@Valid @RequestBody LocalFileProbeDto request, HttpServletResponse response) throws IOException {
        return storage.probe(request.getTicket(), response);
    }

    @PostMapping("/read")
    public void read(@Valid @RequestBody LocalFileReadDto request,
                     @RequestHeader(value = HttpHeaders.RANGE, required = false) String range,
                     HttpServletResponse response) throws IOException {
        storage.read(request.getTicket(), range, response);
    }
}
