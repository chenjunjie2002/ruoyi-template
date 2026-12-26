package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysFileResourceMapper extends BaseMapper<SysFileResource> {
    int batchInsertOrUpdate(@Param("list") List<SysFileResource> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysFileResource> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysFileResource> list);

    int insertOnDuplicateUpdate(SysFileResource record);

    int insertOnDuplicateUpdateSelective(SysFileResource record);

    int registerObjects(@Param("list") List<SysFileResource> files);

    List<SysFileResource> lockObjects(@Param("bucket") String bucket, @Param("keys") List<String> keys);

    List<SysFileResource> lockOwnedFiles(@Param("ids") List<String> ids, @Param("access") FileAccessPojo access);

    List<FileItemVo> selectFiles(@Param("query") FileQueryDto query, @Param("access") FileAccessPojo access,
                                 @Param("page") IPage<FileItemVo> page);

    List<SysFileResource> selectReadableFiles(@Param("ids") List<String> ids, @Param("access") FileAccessPojo access);
}