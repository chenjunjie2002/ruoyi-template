package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.core.page.PageRes;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public interface ISysFileResourceService extends IService<SysFileResource>{

    int batchInsertOrUpdate(List<SysFileResource> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysFileResource> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysFileResource> list);

    int insertOnDuplicateUpdate(SysFileResource record);

    int insertOnDuplicateUpdateSelective(SysFileResource record);

    PageRes<FileItemVo> selectFiles(FileQueryDto query);

    FileSyncVo sync(String continuationToken);

    List<FileLinkVo> links(FileLinkDto request);

    void rename(FileRenameDto request);

    void changeTrash(List<String> fileIds, boolean restore);

    void purge(String fileId);

    FileUploadVo uploadToken(FileUploadDto fileUploadDto);

    void download(CommonDownloadDto commonDownloadDto, HttpServletResponse response);

    void downloadResource(CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response);
}
