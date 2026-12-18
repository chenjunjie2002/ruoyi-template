package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.baomidou.mybatisplus.extension.service.IService;
public interface ISysFileReferenceService extends IService<SysFileReference>{


    int batchInsertOrUpdate(List<SysFileReference> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(List<SysFileReference> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysFileReference> list);

    int insertOnDuplicateUpdate(SysFileReference record);

    int insertOnDuplicateUpdateSelective(SysFileReference record);


    FileAccessPojo access(SysFileResource scope);

    List<FileReferenceVo> references(SysFileResource scope, String fileId);

    void replace(String businessType, String businessId, String content);

    void release(String businessType, List<String> businessIds);

    void register(List<SysFileResource> files);

    String registerHistoryPage(String type, String after);
}

