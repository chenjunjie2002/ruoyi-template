package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

/** 校验岗位名称、编码唯一性和删除限制。 */
@UtilityClass
public class SysPostServiceImplFacility {
    /**
     * 检查岗位名称是否已被其他记录使用，修改时排除自身。
     *
     * @param post 待保存的岗位
     * @param existing 查询到的同名记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 岗位名称已被占用
     */
    public void checkNameUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(post.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位名称已存在");
        }
    }

    /**
     * 校验岗位编码唯一，编辑时排除当前岗位。
     *
     * @param post 待保存的岗位
     * @param existing 同编码记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 岗位编码已被占用
     */
    public void checkCodeUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(post.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位编码已存在");
        }
    }

    /**
     * 删除岗位前检查用户分配关系。
     *
     * @param posts 待删除的岗位
     * @param assigned 尚未解除的用户与岗位关联
     * @throws ServiceException 至少一个岗位仍分配给用户
     */
    public void checkRemovable(List<SysPost> posts, List<SysUserPost> assigned) {
        if (assigned.isEmpty()) {
            return;
        }
        String postId = assigned.getFirst().getSysPostId();
        String name = posts.stream().filter((SysPost post) -> postId.equals(post.getId()))
                .map(SysPost::getPostName).findFirst().orElse(postId);
        throw new ServiceException(name + "已分配，不能删除");
    }
}
