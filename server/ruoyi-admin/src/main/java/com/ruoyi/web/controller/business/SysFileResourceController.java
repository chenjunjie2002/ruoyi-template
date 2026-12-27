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
 * 文件资源中心
 * 按可见范围管理文件目录、临时访问链接和回收站。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/file")
public class SysFileResourceController {
    @Autowired
    private ISysFileResourceService sysFileResourceService;

    /**
     * 分页查询文件资源
     * 按范围筛选，每页最多 100 条。按上传任务查找时须同时提供任务编号、原文件名和原始字节数。
     * 需要 system:file:list 权限。
     *
     * @param fileQueryDto 文件筛选条件、排序方式和分页参数
     * @return 可见文件、引用次数、管理标记及分页信息
     */
    @PostMapping("/list")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public PageRes<FileItemVo> list(@Valid @RequestBody FileQueryDto fileQueryDto) {
        return sysFileResourceService.selectFiles(fileQueryDto);
    }

    /**
     * 同步一批文件目录
     * 首次发送空对象，后续提交上次返回的游标，直到游标为空。未配置存储时 configured 为 false。
     * 需要 system:file:list 权限。
     *
     * @param fileSyncDto 可选的续查游标
     * @return 存储配置状态和下一批游标
     */
    @PostMapping("/sync")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public R<FileSyncVo> sync(@Valid @RequestBody FileSyncDto fileSyncDto) {
        return R.ok(sysFileResourceService.sync(fileSyncDto.getContinuationToken()));
    }

    /**
     * 签发预览或下载链接
     * 为选中的可读文件签发 120 秒内有效的链接，使用 fileId 匹配返回项。
     * 需要 system:file:list 和 system:file:download 权限。
     *
     * @param fileLinkDto 文件编号列表及预览标记
     * @return 各文件的访问地址、到期时间及本地存储所需的读取票据
     */
    @PostMapping("/links")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + DOWNLOAD + "')")
    @Log(title = "文件访问", businessType = BusinessType.OTHER)
    public R<List<FileLinkVo>> links(@Valid @RequestBody FileLinkDto fileLinkDto) {
        return R.ok(sysFileResourceService.links(fileLinkDto));
    }

    /**
     * 重命名文件
     * 仅可修改未放入回收站的文件，必须保留原扩展名。
     * 需要 system:file:list 和 system:file:rename 权限。
     *
     * @param fileRenameDto 文件编号、新文件名和版本号
     * @return 重命名结果
     */
    @PostMapping("/rename")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + RENAME + "')")
    @Log(title = "文件重命名", businessType = BusinessType.UPDATE)
    public R<Void> rename(@Valid @RequestBody FileRenameDto fileRenameDto) {
        sysFileResourceService.rename(fileRenameDto);
        return R.ok();
    }

    /**
     * 将文件移入回收站
     * 只允许移入尚未回收且未被业务引用的文件。需要 system:file:list 和 system:file:remove 权限。
     *
     * @param fileTrashDto 待回收的文件编号列表
     * @return 文件回收结果
     */
    @PostMapping("/trash")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + REMOVE + "')")
    @Log(title = "移入回收站", businessType = BusinessType.DELETE)
    public R<Void> trash(@Valid @RequestBody FileTrashDto fileTrashDto) {
        sysFileResourceService.changeTrash(fileTrashDto.getFileIds(), false);
        return R.ok();
    }

    /**
     * 从回收站恢复文件
     * 将选中的回收站文件恢复到正常目录。需要 system:file:list 和 system:file:restore 权限。
     *
     * @param fileRestoreDto 待恢复的文件编号列表
     * @return 文件恢复结果
     */
    @PostMapping("/restore")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + RESTORE + "')")
    @Log(title = "恢复文件", businessType = BusinessType.UPDATE)
    public R<Void> restore(@Valid @RequestBody FileRestoreDto fileRestoreDto) {
        sysFileResourceService.changeTrash(fileRestoreDto.getFileIds(), true);
        return R.ok();
    }

    /**
     * 彻底删除文件
     * 仅允许删除回收站中上传信息完整且未被引用的文件，同时删除存储对象，无法恢复。
     * 需要 system:file:list 和 system:file:purge 权限。
     *
     * @param request 回收站内的单个文件编号
     * @return 彻底删除结果
     */
    @PostMapping("/remove")
    @PreAuthorize("@ss.hasPermi('" + LIST + "') and @ss.hasPermi('" + PURGE + "')")
    @Log(title = "彻底删除文件", businessType = BusinessType.DELETE)
    public R<Void> purge(@Valid @RequestBody SysFileResourcePurgeDto request) {
        sysFileResourceService.purge(request.getFileId());
        return R.ok();
    }
}
