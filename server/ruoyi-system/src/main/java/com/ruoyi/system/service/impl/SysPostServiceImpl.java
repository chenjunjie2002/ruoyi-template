package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysPostMapper;
import com.ruoyi.system.mapper.SysUserPostMapper;
import com.ruoyi.system.service.ISysPostService;
import com.ruoyi.system.service.impl.facility.SysPostServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 管理岗位及用户的岗位选择信息。
 *
 * @author ruoyi
 */
@Service
public class SysPostServiceImpl extends ServiceImpl<SysPostMapper, SysPost> implements ISysPostService {
    @Autowired
    private SysUserPostMapper userPostMapper;

    /**
     * 按条件查询全部岗位，用于导出等不分页的场景。
     *
     * @param post 岗位筛选条件
     * @return 匹配的岗位列表
     */
    @Override
    public List<SysPost> selectPostList(SysPostQueryPojo post) {
        return baseMapper.selectPostList(post, null);
    }

    /**
     * 分页查询岗位。
     *
     * @param post 岗位筛选条件
     * @param page 请求页码和每页条数
     * @return 填入岗位列表和总数的分页对象
     */
    @Override
    public IPage<SysPost> selectPostList(SysPostQueryPojo post, IPage<SysPost> page) {
        return page.setRecords(baseMapper.selectPostList(post, page));
    }

    /**
     * 读取全部未删除的岗位。
     *
     * @return 按岗位排序值和编号升序排列的岗位列表
     */
    @Override
    public List<SysPost> selectPostAll() {
        return lambdaQuery().orderByAsc(SysPost::getPostSort, SysPost::getId).list();
    }

    /**
     * 按编号查询岗位资料。
     *
     * @param postId 岗位编号
     * @return 岗位资料，不存在时返回 null
     */
    @Override
    public SysPost selectPostById(String postId) {
        return getById(postId);
    }

    /**
     * 查询用户已分配的岗位编号。
     *
     * @param userId 用户编号
     * @return 用于岗位选择器回显的编号列表
     */
    @Override
    public List<String> selectPostListByUserId(String userId) {
        return baseMapper.selectPostListByUserId(userId);
    }

    /**
     * 统计指定岗位的有效用户关联数。
     *
     * @param postId 岗位编号
     * @return 仍关联该岗位的用户数
     */
    @Override
    public int countUserPostById(String postId) {
        return new LambdaQueryChainWrapper<SysUserPost>(userPostMapper).eq(SysUserPost::getSysPostId, postId).count().intValue();
    }

    /**
     * 删除未分配给用户的单个岗位。
     *
     * @param postId 岗位编号
     * @return 实际删除的岗位数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.POST, objectType = ChangeObjectType.POST, action = ChangeAction.DELETE)
    public int deletePostById(String postId) {
        return deletePostByIds(new String[]{postId});
    }

    /**
     * 按编号顺序锁定岗位并批量删除，任一岗位仍关联用户时终止操作。
     *
     * @param postIds 岗位编号数组
     * @return 实际删除的岗位数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.POST, objectType = ChangeObjectType.POST, action = ChangeAction.DELETE)
    public int deletePostByIds(String[] postIds) {
        if (postIds == null || postIds.length == 0 || Arrays.stream(postIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(postIds).distinct().sorted().toList();
        List<SysPost> posts = baseMapper.lockForRemoval(ids);
        if (posts.size() != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        List<SysUserPost> assigned = new LambdaQueryChainWrapper<SysUserPost>(userPostMapper).select(SysUserPost::getSysPostId)
                .in(SysUserPost::getSysPostId, ids).groupBy(SysUserPost::getSysPostId).list();
        SysPostServiceImplFacility.checkRemovable(posts, assigned);
        int rows = baseMapper.update(new SysPost(), Wrappers.<SysPost>lambdaUpdate()
                .in(SysPost::getId, ids)
                .set(SysPost::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysPost::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return rows;
    }

    /**
     * 校验岗位名称和编码唯一后新增岗位。
     *
     * @param post 待新增的岗位资料
     * @return 新增成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.POST, objectType = ChangeObjectType.POST, action = ChangeAction.CREATE,
            idField = SysPost.Fields.id)
    public int insertPost(SysPost post) {
        checkUnique(post, true);
        int rows = baseMapper.insert(post);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        return rows;
    }

    /**
     * 校验名称和编码唯一后按版本更新岗位。
     *
     * @param post 带编号和原版本号的岗位资料
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.POST, objectType = ChangeObjectType.POST, action = ChangeAction.UPDATE,
            idField = SysPost.Fields.id)
    public int updatePost(SysPost post) {
        checkUnique(post, false);
        if (post.getVersion() == null || baseMapper.updateById(post) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 分别校验岗位名称和编码的唯一性，编辑时排除当前岗位。
     *
     * @param post 待校验的岗位
     * @param create 是否为新增操作
     */
    private void checkUnique(SysPost post, boolean create) {
        SysPostServiceImplFacility.checkNameUnique(post,
                lambdaQuery().eq(SysPost::getPostName, post.getPostName()).one(), create);
        SysPostServiceImplFacility.checkCodeUnique(post,
                lambdaQuery().eq(SysPost::getPostCode, post.getPostCode()).one(), create);
    }

    /**
     * 批量插入岗位，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysPost> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除岗位，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的岗位主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新岗位，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysPost> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增岗位，空值字段使用数据库列的默认值。
     *
     * @param list 非空的岗位列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysPost> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入岗位，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的岗位
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysPost record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入岗位，遇到重复键时更新相应字段。
     *
     * @param record 待写入的岗位，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysPost record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
