package com.ruoyi.web.controller.business;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.common.constant.FileConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.system.service.ISysFileReferenceService;
import org.springframework.web.bind.annotation.*;

import org.springframework.beans.factory.annotation.Autowired;

/**
* 文件引用(system/file/reference)表控制层
*
* @author ruoyi
*/
@RestController
@RequestMapping("/system/file/reference")
public class SysFileReferenceController {
/**
* 服务对象
*/
    @Autowired
    private ISysFileReferenceService sysFileReferenceService;


    @GetMapping("/{fileId}")
    @PreAuthorize("@ss.hasPermi('" + FileConstants.LIST + "')")
    public R<List<FileReferenceVo>> references(@PathVariable String fileId) {
        return R.ok(sysFileReferenceService.references(new SysFileResource(), fileId));
    }
}
