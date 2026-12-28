package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.enums.FileBusinessType;
import com.ruoyi.common.enums.FileSource;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import lombok.experimental.UtilityClass;

import java.util.List;

/** 校验业务图片的格式、存储状态及引用权限。 */
@UtilityClass
public class SysFileReferenceServiceImplFacility {

    /**
     * 确认文件在当前账号的可读范围内。
     *
     * @param files 按文件编号和访问范围查询到的记录
     * @throws ServiceException 文件不存在或无权查看
     */
    public void requireReadable(List<SysFileResource> files) {
        if (files.isEmpty()) {
            throw new ServiceException("文件不存在或无权查看");
        }
    }

    /**
     * 要求头像业务能够从提交的地址中识别文件。
     *
     * @param type 引用业务类型
     * @param missing 是否未找到有效的图片对象
     * @throws ServiceException 头像地址无效
     */
    public void checkAvatar(String type, boolean missing) {
        if (missing && FileBusinessType.AVATAR.getValue().equals(type)) {
            throw new ServiceException("头像地址不正确");
        }
    }

    /**
     * 确保引用的对象均已登记且未移入回收站。
     *
     * @param requested 期望关联的文件数
     * @param stored 按对象键锁定的文件记录
     * @throws ServiceException 存在缺失或已回收的文件
     */
    public void checkStored(int requested, List<SysFileResource> stored) {
        if (stored.size() != requested || stored.stream().anyMatch((SysFileResource file) -> file.getTrashTime() != null)) {
            throw new ServiceException("图片已移入回收站或已删除，请重新上传");
        }
    }

    /**
     * 核验图片的 MIME 类型和文件大小，头像还须为 PNG。
     *
     * @param sourceKey 文件来源
     * @param type 存储端返回的 MIME 类型
     * @param size 文件大小，单位为字节
     * @throws ServiceException 图片类型不符合来源要求或大小超出限制
     */
    public void checkImage(String sourceKey, String type, long size) {
        if (!StrUtil.startWithIgnoreCase(type, "image/")
                || FileSource.AVATAR.getValue().equals(sourceKey) && !MimeTypeUtils.IMAGE_PNG.equalsIgnoreCase(type)) {
            throw new ServiceException("文件格式不正确");
        }
        if (size < 1 || size > Constants.FILE_MAX_BYTES) {
            throw new ServiceException("图片文件大小不正确");
        }
    }
}
