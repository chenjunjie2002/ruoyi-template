package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.framework.web.service.LocalFileStorage;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** 本地模式的二进制传输入口，读、写、重试探测各用独立短期票据。 */
@RestController
@Anonymous
@RequiredArgsConstructor
@ConditionalOnProperty(name = "storage.type", havingValue = "local")
@RequestMapping(FileConstants.LOCAL_API)
public class LocalFileController {
    private final LocalFileStorage storage;

    @PostMapping("/upload")
    public void upload(@RequestParam String ticket, @RequestParam MultipartFile file, HttpServletResponse response)
            throws IOException {
        storage.upload(ticket, file, response);
    }

    @RequestMapping(value = "/probe/{ticket}", method = RequestMethod.HEAD)
    public void probe(@PathVariable String ticket, HttpServletResponse response) throws IOException {
        storage.probe(ticket, response);
    }

    @GetMapping("/read/{ticket}")
    public void read(@PathVariable String ticket, @RequestHeader(value = HttpHeaders.RANGE, required = false) String range,
                     HttpServletResponse response) throws IOException {
        storage.read(ticket, range, response);
    }
}
