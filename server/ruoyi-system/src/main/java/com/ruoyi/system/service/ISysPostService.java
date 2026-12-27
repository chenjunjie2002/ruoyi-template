package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;

import java.util.List;

/**
 * 管理岗位及用户的岗位选择信息。
 *
 * @author ruoyi
 */
public interface ISysPostService extends IService<SysPost> {
    /**
     * 按条件查询全部岗位，用于导出等不分页的场景。
     *
     * @param post 岗位筛选条件
     * @return 匹配的岗位列表
     */
    public List<SysPost> selectPostList(SysPostQueryPojo post);

    /**
     * 分页查询岗位。
     *
     * @param post 岗位筛选条件
     * @param page 请求页码和每页条数
     * @return 填入岗位列表和总数的分页对象
     */
    public IPage<SysPost> selectPostList(SysPostQueryPojo post, IPage<SysPost> page);

    /**
     * 读取全部未删除的岗位。
     *
     * @return 按岗位排序值和编号升序排列的岗位列表
     */
    public List<SysPost> selectPostAll();

    /**
     * 按编号查询岗位资料。
     *
     * @param postId 岗位编号
     * @return 岗位资料，不存在时返回 null
     */
    public SysPost selectPostById(String postId);

    /**
     * 查询用户已分配的岗位编号。
     *
     * @param userId 用户编号
     * @return 用于岗位选择器回显的编号列表
     */
    public List<String> selectPostListByUserId(String userId);

    /**
     * 统计指定岗位的有效用户关联数。
     *
     * @param postId 岗位编号
     * @return 仍关联该岗位的用户数
     */
    public int countUserPostById(String postId);

    /**
     * 删除未分配给用户的单个岗位。
     *
     * @param postId 岗位编号
     * @return 实际删除的岗位数
     */
    public int deletePostById(String postId);

    /**
     * 按编号顺序锁定岗位并批量删除，任一岗位仍关联用户时终止操作。
     *
     * @param postIds 岗位编号数组
     * @return 实际删除的岗位数
     */
    public int deletePostByIds(String[] postIds);

    /**
     * 校验岗位名称和编码唯一后新增岗位。
     *
     * @param post 待新增的岗位资料
     * @return 新增成功时返回 1
     */
    public int insertPost(SysPost post);

    /**
     * 校验名称和编码唯一后按版本更新岗位。
     *
     * @param post 带编号和原版本号的岗位资料
     * @return 更新成功时返回 1
     */
    public int updatePost(SysPost post);

    /**
     * 批量插入岗位，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysPost> list);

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
    int updateBatch(List<SysPost> list);

    /**
     * 批量新增岗位，空值字段使用数据库列的默认值。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysPost> list);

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
