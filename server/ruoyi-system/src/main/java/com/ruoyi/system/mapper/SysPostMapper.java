package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 维护岗位资料，读取用户的岗位关联并锁定待引用或删除的岗位。
 *
 * @author ruoyi
 */
public interface SysPostMapper extends BaseMapper<SysPost> {
    /**
     * 按主键顺序锁定未删除的岗位，供建立关联前核对。
     *
     * @param ids 待引用的岗位编号列表
     * @return 实际锁定的岗位编号
     */
    List<String> lockReferences(@Param("ids") List<String> ids);

    /**
     * 按条件查询岗位。
     *
     * @param query 岗位筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的岗位列表
     */
    List<SysPost> selectPostList(@Param("query") SysPostQueryPojo query, @Param("page") IPage<SysPost> page);

    /**
     * 按主键顺序锁定尚未删除的岗位，供删除前校验。
     *
     * @param ids 待删除的岗位编号列表
     * @return 锁定的岗位，不含已删除或不存在的记录
     */
    List<SysPost> lockForRemoval(@Param("ids") List<String> ids);

    /**
     * 查询用户已关联的未删除岗位编号。
     *
     * @param userId 用户编号
     * @return 供岗位选择器回显的岗位编号
     */
    List<String> selectPostListByUserId(@Param("userId") String userId);

    /**
     * 按用户名查询已关联岗位的编号、名称和编码。
     *
     * @param userName 登录用户名
     * @return 按岗位排序值和编号排列的岗位
     */
    List<SysPost> selectPostsByUserName(@Param("userName") String userName);

    /**
     * 批量插入岗位，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysPost> list);

    /**
     * 按主键批量物理删除岗位，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的岗位主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新岗位，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysPost> list);

    /**
     * 批量新增岗位，空值字段使用数据库列的默认值。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysPost> list);

    /**
     * 插入岗位，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的岗位
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysPost record);

    /**
     * 仅使用有值的字段插入岗位，遇到重复键时更新相应字段。
     *
     * @param record 待写入的岗位，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysPost record);
}
