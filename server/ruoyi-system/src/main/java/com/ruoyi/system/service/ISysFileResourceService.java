package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.CommonDownloadDto;
import com.ruoyi.common.core.domain.dto.CommonResourceDownloadDto;
import com.ruoyi.common.core.domain.dto.FileLinkDto;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.dto.FileRenameDto;
import com.ruoyi.common.core.domain.dto.FileUploadDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import com.ruoyi.common.core.domain.vo.FileLinkVo;
import com.ruoyi.common.core.domain.vo.FileSyncVo;
import com.ruoyi.common.core.domain.vo.FileUploadVo;
import com.ruoyi.common.core.page.PageRes;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/** 管理文件上传、访问授权、目录同步和回收站。 */
public interface ISysFileResourceService extends IService<SysFileResource>{

    /**
     * 批量插入文件资源，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysFileResource> list);

    /**
     * 按主键批量物理删除文件资源，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的文件资源主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新文件资源，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysFileResource> list);

    /**
     * 批量新增文件资源，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysFileResource> list);

    /**
     * 插入文件资源，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的文件资源
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysFileResource record);

    /**
     * 仅使用有值的字段插入文件资源，遇到重复键时更新相应字段。
     *
     * @param record 待写入的文件资源，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysFileResource record);

    /**
     * 根据文件权限和筛选条件分页查询文件，支持定位当前用户的上传任务。
     *
     * @param query 文件筛选条件及分页参数
     * @return 包含引用计数和管理权限的文件分页结果
     */
    PageRes<FileItemVo> selectFiles(FileQueryDto query);

    /**
     * 按访问权限扫描一页资源目录，过滤不合规对象并登记新文件。
     *
     * @param continuationToken 上一页返回的分页令牌，首次查询可为空
     * @return 对象存储配置状态及下一页令牌
     */
    FileSyncVo sync(String continuationToken);

    /**
     * 校验所有文件可读后，按预览或下载方式批量生成限时链接。
     *
     * @param request 文件编号集合及预览标记
     * @return 按文件编号去重后的签名链接列表
     */
    List<FileLinkVo> links(FileLinkDto request);

    /**
     * 校验管理权限、文件名和版本后修改展示名称，保留原存储对象键。
     *
     * @param request 文件编号、目标名称和原版本号
     */
    void rename(FileRenameDto request);

    /**
     * 批量移入回收站或恢复文件，移入前要求全部文件均无有效引用。
     *
     * @param fileIds 待处理的文件编号列表
     * @param restore 为 true 时恢复文件，为 false 时移入回收站
     */
    void changeTrash(List<String> fileIds, boolean restore);

    /**
     * 彻底清理回收站中未被引用的文件，逻辑删除资源记录并移除存储对象。
     *
     * @param fileId 待清理的文件编号
     */
    void purge(String fileId);

    /**
     * 校验上传来源、权限和文件信息，由服务端生成对象键及上传签名。
     *
     * @param fileUploadDto 上传来源、文件名、字节数和可选的上传任务编号
     * @return 带对象键的上传凭证，业务图片还包含访问地址
     */
    FileUploadVo uploadToken(FileUploadDto fileUploadDto);

    /**
     * 校验文件名后输出本地下载目录中的文件，并按请求决定是否删除源文件。
     *
     * @param commonDownloadDto 下载文件名及完成后删除标记
     * @param response 接收附件内容的 HTTP 响应
     */
    void download(CommonDownloadDto commonDownloadDto, HttpServletResponse response);

    /**
     * 校验资源路径后从本地资源目录下载文件。
     *
     * @param commonResourceDownloadDto 带资源前缀的文件路径
     * @param response 接收附件内容的 HTTP 响应
     */
    void downloadResource(CommonResourceDownloadDto commonResourceDownloadDto, HttpServletResponse response);
}
