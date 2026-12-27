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
 * 通用文件服务
 * 签发上传凭据，并提供临时文件和本地资源下载。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/common")
public class CommonController {
    @Autowired
    private ISysFileResourceService fileResourceService;

    /**
     * 下载临时文件
     * 按下载目录中的文件名返回附件，delete 为 true 时发送后删除源文件。需要登录。
     *
     * @param commonDownloadDto 临时文件名及下载后删除标记
     * @param response 输出临时文件的二进制内容
     */
    @PostMapping("/download")
    public void fileDownload(@Valid @RequestBody CommonDownloadDto commonDownloadDto, HttpServletResponse response) {
        fileResourceService.download(commonDownloadDto, response);
    }

    /**
     * 申请单文件上传凭据
     * 按来源和文件名签发凭据。云存储按签名字段直传，本地存储使用上传票据提交 JSON。需要登录。
     *
     * @param fileUploadDto 文件名、来源及可选的上传任务编号和字节数
     * @return 上传地址、对象键及对应存储方式的上传和重试凭据
     */
    @PostMapping("/uploadToken")
    public R<FileUploadVo> uploadToken(@Valid @RequestBody FileUploadDto fileUploadDto) {
        return R.ok(fileResourceService.uploadToken(fileUploadDto));
    }

    /**
     * 下载本地资源
     * 按服务端资源路径读取文件并作为附件发送。需要登录。
     *
     * @param commonResourceDownloadDto 本地资源路径
     * @param response 输出资源文件的二进制内容
     */
    @PostMapping("/download/resource")
    public void resourceDownload(@Valid @RequestBody CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response) {
        fileResourceService.downloadResource(commonResourceDownloadDto, response);
    }
}
