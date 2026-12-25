package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysFileReferenceServiceImplFacility {

    public void requireReadable(List<SysFileResource> files) {
        if (files.isEmpty()) {
            throw new ServiceException("文件不存在或无权查看");
        }
    }

    public void checkAvatar(String type, boolean history, boolean missing) {
        if (missing && !history && FileConstants.AVATAR.equals(type)) {
            throw new ServiceException("头像地址不正确");
        }
    }

    public void checkStored(int requested, List<SysFileResource> stored) {
        if (stored.size() != requested || stored.stream().anyMatch(file -> file.getTrashTime() != null)) {
            throw new ServiceException("图片已移入回收站或已删除，请重新上传");
        }
    }

    public void checkImage(String sourceKey, String type, long size) {
        if (!StrUtil.startWithIgnoreCase(type, "image/")
                || FileConstants.AVATAR.equals(sourceKey) && !MimeTypeUtils.IMAGE_PNG.equalsIgnoreCase(type)) {
            throw new ServiceException("文件格式不正确");
        }
        if (size < 1 || size > Constants.FILE_MAX_BYTES) {
            throw new ServiceException("图片文件大小不正确");
        }
    }
}
