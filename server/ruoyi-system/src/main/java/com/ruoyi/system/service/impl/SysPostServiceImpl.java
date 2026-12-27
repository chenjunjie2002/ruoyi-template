package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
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

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 岗位信息 服务层处理
 *
 * @author ruoyi
 */
@Service
public class SysPostServiceImpl extends ServiceImpl<SysPostMapper, SysPost> implements ISysPostService {
    @Autowired
    private SysUserPostMapper userPostMapper;

    /**
     * 查询岗位信息集合
     *
     * @param post 岗位信息
     * @return 岗位信息集合
     */
    @Override
    public List<SysPost> selectPostList(SysPostQueryPojo post) {
        return baseMapper.selectPostList(post, null);
    }

    @Override
    public IPage<SysPost> selectPostList(SysPostQueryPojo post, IPage<SysPost> page) {
        return page.setRecords(baseMapper.selectPostList(post, page));
    }

    /**
     * 查询所有岗位
     *
     * @return 岗位列表
     */
    @Override
    public List<SysPost> selectPostAll() {
        return lambdaQuery().orderByAsc(SysPost::getPostSort, SysPost::getId).list();
    }

    /**
     * 通过岗位ID查询岗位信息
     *
     * @param postId 岗位ID
     * @return 角色对象信息
     */
    @Override
    public SysPost selectPostById(String postId) {
        return getById(postId);
    }

    /**
     * 根据用户ID获取岗位选择框列表
     *
     * @param userId 用户ID
     * @return 选中岗位ID列表
     */
    @Override
    public List<String> selectPostListByUserId(String userId) {
        return baseMapper.selectPostListByUserId(userId);
    }

    /**
     * 通过岗位ID查询岗位使用数量
     *
     * @param postId 岗位ID
     * @return 结果
     */
    @Override
    public int countUserPostById(String postId) {
        return new LambdaQueryChainWrapper<SysUserPost>(userPostMapper).eq(SysUserPost::getSysPostId, postId).count().intValue();
    }

    /**
     * 删除岗位信息
     *
     * @param postId 岗位ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = DELETE)
    public int deletePostById(String postId) {
        return deletePostByIds(new String[]{postId});
    }

    /**
     * 批量删除岗位信息
     *
     * @param postIds 需要删除的岗位ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = DELETE)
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
                .set(SysPost::getDelFlag, Constants.DELETED)
                .setIncrBy(SysPost::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return rows;
    }

    /**
     * 新增保存岗位信息
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = CREATE, idField = SysPost.Fields.id)
    public int insertPost(SysPost post) {
        checkUnique(post, true);
        int rows = baseMapper.insert(post);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        return rows;
    }

    /**
     * 修改保存岗位信息
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = UPDATE, idField = SysPost.Fields.id)
    public int updatePost(SysPost post) {
        checkUnique(post, false);
        if (post.getVersion() == null || baseMapper.updateById(post) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    private void checkUnique(SysPost post, boolean create) {
        SysPostServiceImplFacility.checkNameUnique(post,
                lambdaQuery().eq(SysPost::getPostName, post.getPostName()).one(), create);
        SysPostServiceImplFacility.checkCodeUnique(post,
                lambdaQuery().eq(SysPost::getPostCode, post.getPostCode()).one(), create);
    }

    @Override
    public int batchInsertOrUpdate(List<SysPost> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysPost> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysPost> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysPost record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysPost record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
