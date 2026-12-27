package com.ruoyi.common.interf;

import com.ruoyi.common.core.domain.pojo.FilePagePojo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.exception.ServiceException;

import java.util.Date;

/** 业务层决定权限和对象键，存储实现负责具体协议及密钥。 */
public interface IFileStorage {
    /**
     * 检查当前存储后端是否具备服务所需的配置。
     *
     * @return 可以使用该存储时为 true
     */
    default boolean isConfigured() {
        return true;
    }

    /**
     * 获取文件登记使用的存储空间标识，避免跨存储空间误操作同名对象。
     *
     * @return 与文件元数据对应的存储空间名
     */
    String getBucket();

    /**
     * 取得客户端访问公开资源时使用的地址前缀。
     *
     * @return 公开资源根地址
     */
    String getResourceHost();

    /**
     * 取得客户端提交上传请求的地址前缀。
     *
     * @return 上传根地址
     */
    default String getUploadHost() {
        return getResourceHost();
    }

    /**
     * 为单个对象签发上传凭据，可同时签发重试前的探测凭据。
     *
     * @param key 服务端分配的对象键
     * @param contentType 允许上传的媒体类型
     * @param size 指定的文件字节数，未指定时使用全局大小限制
     * @param probe 是否需要探测已上传对象
     * @return 上传地址、签名或本地票据及成功状态码
     */
    FileUploadVo signUpload(String key, String contentType, Long size, boolean probe);

    /**
     * 按对象键前缀分批列出文件。
     *
     * @param prefix 限定扫描范围的键前缀
     * @param continuation 上一次返回的游标，首批传 null
     * @param limit 本批最多读取的对象数
     * @return 对象元数据及下一批游标
     */
    FilePagePojo list(String prefix, String continuation, int limit);

    /**
     * 读取单个文件的存储信息。
     *
     * @param key 待读取的对象键
     * @return 文件大小、修改时间等元数据
     */
    FilePagePojo.Entry metadata(String key);

    /**
     * 为预览或下载签发临时访问凭据。
     *
     * @param key 可访问的对象键
     * @param disposition 响应的 Content-Disposition 值
     * @param contentType 读取时使用的媒体类型
     * @param expires 凭据过期时间
     * @return 临时地址及本地模式所需的读取票据
     */
    FileLinkVo signRead(String key, String disposition, String contentType, Date expires);

    /**
     * 从当前存储空间移除指定文件。
     *
     * @param key 待删除的对象键
     */
    void delete(String key);

    /**
     * 将存储异常转换为保留原始原因的业务异常。
     *
     * @param message 业务提示
     * @param cause 底层存储异常
     * @return 带原因链的业务异常
     */
    static ServiceException failure(String message, Exception cause) {
        ServiceException error = new ServiceException(message);
        error.initCause(cause);
        return error;
    }
}
