package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.system.service.ISysFileResourceService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通用请求处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/common")
public class CommonController {
    @Autowired
    private ISysFileResourceService fileResourceService;

    @PostMapping("/download")
    public void fileDownload(@Valid @RequestBody CommonDownloadDto commonDownloadDto, HttpServletResponse response) {
        fileResourceService.download(commonDownloadDto, response);
    }

    /**
     * 为当前用户的单个文件签发上传表单，云存储由客户端直传。
     */
    @PostMapping("/uploadToken")
    public R<FileUploadVo> uploadToken(@Valid @RequestBody FileUploadDto fileUploadDto) {
        return R.ok(fileResourceService.uploadToken(fileUploadDto));
    }

    /**
     * 本地资源通用下载
     */
    @PostMapping("/download/resource")
    public void resourceDownload(@Valid @RequestBody CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response) {
        fileResourceService.downloadResource(commonResourceDownloadDto, response);
    }
}
