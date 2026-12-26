package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.dto.FileRestoreDto;
import com.ruoyi.common.core.domain.dto.FileSyncDto;
import com.ruoyi.common.core.domain.dto.FileTrashDto;
import com.ruoyi.common.core.domain.dto.SysFileResourcePurgeDto;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysFileResourceService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.ruoyi.common.constant.FileConstants.*;

/**
 * 文件资源(system/file)表控制层
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/file")
public class SysFileResourceController {
    @Autowired
    private ISysFileResourceService sysFileResourceService;

    @PostMapping("/list")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public PageRes<FileItemVo> list(@Valid @RequestBody FileQueryDto fileQueryDto) {
        return sysFileResourceService.selectFiles(fileQueryDto);
    }

    @PostMapping("/sync")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public R<FileSyncVo> sync(@Valid @RequestBody FileSyncDto fileSyncDto) {
        return R.ok(sysFileResourceService.sync(fileSyncDto.getContinuationToken()));
    }

    @PostMapping("/links")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + DOWNLOAD + "')")
    @Log(title = "文件访问", businessType = BusinessType.OTHER)
    public R<List<FileLinkVo>> links(@Valid @RequestBody FileLinkDto fileLinkDto) {
        return R.ok(sysFileResourceService.links(fileLinkDto));
    }

    @PostMapping("/rename")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + RENAME + "')")
    @Log(title = "文件重命名", businessType = BusinessType.UPDATE)
    public R<Void> rename(@Valid @RequestBody FileRenameDto fileRenameDto) {
        sysFileResourceService.rename(fileRenameDto);
        return R.ok();
    }

    @PostMapping("/trash")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + REMOVE + "')")
    @Log(title = "移入回收站", businessType = BusinessType.DELETE)
    public R<Void> trash(@Valid @RequestBody FileTrashDto fileTrashDto) {
        sysFileResourceService.changeTrash(fileTrashDto.getFileIds(), false);
        return R.ok();
    }

    @PostMapping("/restore")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + RESTORE + "')")
    @Log(title = "恢复文件", businessType = BusinessType.UPDATE)
    public R<Void> restore(@Valid @RequestBody FileRestoreDto fileRestoreDto) {
        sysFileResourceService.changeTrash(fileRestoreDto.getFileIds(), true);
        return R.ok();
    }

    @PostMapping("/remove")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + PURGE + "')")
    @Log(title = "彻底删除文件", businessType = BusinessType.DELETE)
    public R<Void> purge(@Valid @RequestBody SysFileResourcePurgeDto request) {
        sysFileResourceService.purge(request.getFileId());
        return R.ok();
    }
}
