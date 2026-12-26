package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysDictDataMapper extends BaseMapper<SysDictData> {
    List<SysDictData> selectDictDataList(@Param("query") SysDictDataQueryPojo query,
                                          @Param("page") IPage<SysDictData> page);

    SysDictData selectDictDataById(@Param("dictCode") String dictCode);

    String selectDictLabel(@Param("dictType") String dictType, @Param("dictValue") String dictValue);

    List<SysDictData> selectByIdsWithType(@Param("ids") List<String> ids);

    List<SysDictData> selectEnabledByTypes(@Param("types") List<String> types, @Param("status") String status);

    int deleteDictDataByIds(@Param("records") List<SysDictData> records, @Param("operator") String operator);

    int batchInsertOrUpdate(@Param("list") List<SysDictData> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysDictData> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysDictData> list);

    int insertOnDuplicateUpdate(SysDictData record);

    int insertOnDuplicateUpdateSelective(SysDictData record);
}
