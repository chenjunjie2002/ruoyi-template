package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysDictTypeMapper extends BaseMapper<SysDictType> {
    List<SysDictType> selectDictTypeList(@Param("query") SysDictTypeQueryPojo query,
                                          @Param("page") IPage<SysDictType> page);

    SysDictType lockByType(@Param("dictType") String dictType);

    List<SysDictType> lockForMove(@Param("sourceId") String sourceId, @Param("dictType") String dictType);

    List<SysDictType> lockByIds(@Param("ids") List<String> ids);

    int deleteDictTypeByIds(@Param("records") List<SysDictType> records, @Param("operator") String operator);

    int batchInsertOrUpdate(@Param("list") List<SysDictType> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysDictType> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysDictType> list);

    int insertOnDuplicateUpdate(SysDictType record);

    int insertOnDuplicateUpdateSelective(SysDictType record);
}
