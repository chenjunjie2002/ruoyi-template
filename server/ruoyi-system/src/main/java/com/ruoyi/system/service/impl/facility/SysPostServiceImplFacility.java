package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysPostServiceImplFacility {
    public void checkNameUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(post.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位名称已存在");
        }
    }

    public void checkCodeUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(post.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位编码已存在");
        }
    }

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
