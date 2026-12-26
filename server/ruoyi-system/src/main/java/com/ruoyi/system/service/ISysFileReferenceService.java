package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;

import java.util.List;

public interface ISysFileReferenceService extends IService<SysFileReference> {


    int batchInsertOrUpdate(List<SysFileReference> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysFileReference> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysFileReference> list);

    int insertOnDuplicateUpdate(SysFileReference record);

    int insertOnDuplicateUpdateSelective(SysFileReference record);


    FileAccessPojo access(FileAccessPojo accessScope);

    List<FileReferenceVo> references(FileAccessPojo accessScope, String fileId);

    void replace(String businessType, String businessId, String content);

    void release(String businessType, List<String> businessIds);

    void register(List<SysFileResource> files);
}

