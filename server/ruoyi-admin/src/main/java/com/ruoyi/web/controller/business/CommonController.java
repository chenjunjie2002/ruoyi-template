package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.OssUploadDto;
import com.ruoyi.common.core.domain.vo.OssUploadVo;
import com.ruoyi.system.service.ISysFileResourceService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/download")
    public void fileDownload(@Valid CommonDownloadDto commonDownloadDto, HttpServletResponse response) {
        fileResourceService.download(commonDownloadDto, response);
    }

    /**
     * 每次只签发一个当前用户的对象，文件内容不经过应用服务器。
     */
    @PostMapping("/uploadToken")
    public R<OssUploadVo> uploadToken(@Valid @RequestBody OssUploadDto ossUploadDto) {
        return R.ok(fileResourceService.uploadToken(ossUploadDto));
    }

    /**
     * 本地资源通用下载
     */
    @GetMapping("/download/resource")
    public void resourceDownload(@Valid CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response) {
        fileResourceService.downloadResource(commonResourceDownloadDto, response);
    }
}
