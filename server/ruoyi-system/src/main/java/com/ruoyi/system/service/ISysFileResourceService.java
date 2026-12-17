package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.page.TableDataInfo;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.baomidou.mybatisplus.extension.service.IService;
public interface ISysFileResourceService extends IService<SysFileResource>{


    int batchInsertOrUpdate(List<SysFileResource> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysFileResource> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysFileResource> list);

    int insertOnDuplicateUpdate(SysFileResource record);

    int insertOnDuplicateUpdateSelective(SysFileResource record);


    TableDataInfo<FileItemVo> selectFiles(FileQueryDto query);

    void registerHistory();

    FileSyncVo sync(String continuationToken);

    List<FileLinkVo> links(FileLinkDto request);

    void rename(FileRenameDto request);

    void changeTrash(List<String> fileIds, boolean restore);

    void purge(String fileId);
}

