package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysPostServiceImplFacility {
    public void checkNameUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getPostId().equals(post.getPostId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位名称已存在");
        }
    }

    public void checkCodeUnique(SysPost post, SysPost existing, boolean create) {
        if (existing != null && (create || !existing.getPostId().equals(post.getPostId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "岗位'" + post.getPostName() + "'失败，岗位编码已存在");
        }
    }

    public void checkRemovable(String assignedPost) {
        if (assignedPost != null) {
            throw new ServiceException(assignedPost + "已分配,不能删除");
        }
    }
}
