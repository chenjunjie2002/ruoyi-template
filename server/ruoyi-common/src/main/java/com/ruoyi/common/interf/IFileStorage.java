package com.ruoyi.common.interf;

import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.exception.ServiceException;

import java.util.Date;

/**
 * 业务层决定权限和对象键，存储实现负责具体协议及密钥。
 */
public interface IFileStorage {
    default boolean isConfigured() {
        return true;
    }

    /**
     * 数据库中的存储空间标识，切换服务商后不能误删其他空间的同名对象。
     */
    String getBucket();

    String getResourceHost();

    default String getUploadHost() {
        return getResourceHost();
    }

    FileUploadVo signUpload(String key, String contentType, Long size, boolean probe);

    FilePagePojo list(String prefix, String continuation, int limit);

    FilePagePojo.Entry metadata(String key);

    FileLinkVo signRead(String key, String disposition, String contentType, Date expires);

    void delete(String key);

    static ServiceException failure(String message, Exception cause) {
        ServiceException error = new ServiceException(message);
        error.initCause(cause);
        return error;
    }
}
