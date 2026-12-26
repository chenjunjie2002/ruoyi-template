package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 岗位信息 数据层
 *
 * @author ruoyi
 */
public interface SysPostMapper extends BaseMapper<SysPost> {
    List<String> lockReferences(@Param("ids") List<String> ids);

    List<SysPost> selectPostList(@Param("query") SysPostQueryPojo query, @Param("page") IPage<SysPost> page);

    List<SysPost> lockForRemoval(@Param("ids") List<String> ids);

    List<String> selectPostListByUserId(@Param("userId") String userId);

    List<SysPost> selectPostsByUserName(@Param("userName") String userName);

    int batchInsertOrUpdate(@Param("list") List<SysPost> list);

    int deleteByPrimaryKeyIn(List<String> list);

    int updateBatch(@Param("list") List<SysPost> list);

    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysPost> list);

    int insertOnDuplicateUpdate(SysPost record);

    int insertOnDuplicateUpdateSelective(SysPost record);
}
