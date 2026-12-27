package com.ruoyi.web.controller.business;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.FileReferencesDto;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.system.service.ISysFileReferenceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文件引用
 * 查看可访问文件与头像、公告等业务记录的关联。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/file/reference")
public class SysFileReferenceController {
    @Autowired
    private ISysFileReferenceService sysFileReferenceService;

    /**
     * 查询文件引用明细
     * 按文件编号和当前用户权限读取引用来源。需要 system:file:list 权限。
     *
     * @param request 文件编号
     * @return 关联业务的类型、记录编号和名称
     */
    @PostMapping("/detail")
    @PreAuthorize("@ss.hasPermi('" + FileConstants.LIST + "')")
    public R<List<FileReferenceVo>> references(@Valid @RequestBody FileReferencesDto request) {
        return R.ok(sysFileReferenceService.references(new FileAccessPojo(), request.getFileId()));
    }
}
