package com.ruoyi.system.mapper;

import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface SysFileReferenceMapper extends BaseMapper<SysFileReference> {
    int batchInsertOrUpdate(@Param("list") List<SysFileReference> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysFileReference> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysFileReference> list);

    int insertOnDuplicateUpdate(SysFileReference record);

    int insertOnDuplicateUpdateSelective(SysFileReference record);

    int linkObjects(@Param("list") List<SysFileReference> references);

    List<FileReferenceVo> selectReferences(@Param("fileId") String fileId, @Param("access") FileAccessPojo access);

    List<SysUser> selectAvatarPage(@Param("after") String after, @Param("limit") int limit);

    List<SysNotice> selectNoticePage(@Param("after") String after, @Param("limit") int limit);
}