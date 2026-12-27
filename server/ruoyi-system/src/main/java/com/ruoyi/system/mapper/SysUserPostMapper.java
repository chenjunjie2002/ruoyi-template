package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 维护用户与岗位的关联，统计岗位的用户分配数量。
 *
 * @author ruoyi
 */
public interface SysUserPostMapper extends BaseMapper<SysUserPost> {
    /**
     * 逻辑删除单个用户的全部岗位关联。
     *
     * @param userId 用户编号
     * @return 移除的关联数
     */
    public int deleteUserPostByUserId(String userId);

    /**
     * 统计指定岗位仍被用户引用的次数。
     *
     * @param postId 岗位编号
     * @return 未删除的用户与岗位关联数
     */
    public int countUserPostById(String postId);

    /**
     * 批量逻辑删除指定用户的岗位关联。
     *
     * @param ids 用户编号数组
     * @return 移除的关联数
     */
    public int deleteUserPost(@Param("ids") String[] ids);

    /**
     * 批量登记用户的岗位，恢复已删除的相同关联。
     *
     * @param userPostList 用户与岗位关联列表
     * @return 数据库返回的受影响行数
     */
    public int batchUserPost(List<SysUserPost> userPostList);

    /**
     * 批量插入用户与岗位关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户与岗位关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysUserPost> list);

    /**
     * 批量新增用户与岗位关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户与岗位关联列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUserPost> list);

    /**
     * 插入用户与岗位关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户与岗位关联
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysUserPost record);

    /**
     * 仅使用有值的字段插入用户与岗位关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户与岗位关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysUserPost record);
}
