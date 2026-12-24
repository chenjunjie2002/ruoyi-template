package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUserPost;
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
    private SysPostMapper postMapper;

    @Autowired
    private SysUserPostMapper userPostMapper;

    /**
     * 查询岗位信息集合
     *
     * @param post 岗位信息
     * @return 岗位信息集合
     */
    @Override
    public List<SysPost> selectPostList(SysPost post) {
        return postMapper.selectPostList(post);
    }

    /**
     * 查询所有岗位
     *
     * @return 岗位列表
     */
    @Override
    public List<SysPost> selectPostAll() {
        return postMapper.selectPostAll();
    }

    /**
     * 通过岗位ID查询岗位信息
     *
     * @param postId 岗位ID
     * @return 角色对象信息
     */
    @Override
    public SysPost selectPostById(String postId) {
        return postMapper.selectPostById(postId);
    }

    /**
     * 根据用户ID获取岗位选择框列表
     *
     * @param userId 用户ID
     * @return 选中岗位ID列表
     */
    @Override
    public List<String> selectPostListByUserId(String userId) {
        return postMapper.selectPostListByUserId(userId);
    }

    /**
     * 通过岗位ID查询岗位使用数量
     *
     * @param postId 岗位ID
     * @return 结果
     */
    @Override
    public int countUserPostById(String postId) {
        return userPostMapper.countUserPostById(postId);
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
        SysPostServiceImplFacility.checkRemovable(findAssignedPost(postId));
        return postMapper.deletePostById(postId);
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
        SysPostServiceImplFacility.checkRemovable(findAssignedPost(postIds));
        return postMapper.deletePostByIds(postIds);
    }

    /**
     * 新增保存岗位信息
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = CREATE, idField = SysPost.Fields.postId)
    public int insertPost(SysPost post) {
        SysPostServiceImplFacility.checkNameUnique(post, postMapper.checkPostNameUnique(post.getPostName()), true);
        SysPostServiceImplFacility.checkCodeUnique(post, postMapper.checkPostCodeUnique(post.getPostCode()), true);
        post.setPostId(IdWorker.getIdStr());
        return postMapper.insertPost(post);
    }

    /**
     * 修改保存岗位信息
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = POST, action = UPDATE, idField = SysPost.Fields.postId)
    public int updatePost(SysPost post) {
        SysPostServiceImplFacility.checkNameUnique(post, postMapper.checkPostNameUnique(post.getPostName()), false);
        SysPostServiceImplFacility.checkCodeUnique(post, postMapper.checkPostCodeUnique(post.getPostCode()), false);
        return postMapper.updatePost(post);
    }

    private String findAssignedPost(String... postIds) {
        List<SysUserPost> used = new LambdaQueryChainWrapper<>(userPostMapper).select(SysUserPost::getPostId)
                .in(SysUserPost::getPostId, Arrays.asList(postIds)).groupBy(SysUserPost::getPostId).list();
        if (used.isEmpty()) {
            return null;
        }
        String id = used.get(0).getPostId();
        SysPost post = getById(id);
        return post == null ? id : post.getPostName();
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
