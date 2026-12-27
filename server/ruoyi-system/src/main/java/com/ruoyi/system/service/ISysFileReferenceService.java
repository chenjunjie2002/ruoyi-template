package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;

import java.util.List;

/** 登记文件资源，维护头像和通知公告的文件引用。 */
public interface ISysFileReferenceService extends IService<SysFileReference>{


    /**
     * 批量插入文件引用，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysFileReference> list);

    /**
     * 按主键批量物理删除文件引用，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的文件引用主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新文件引用，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysFileReference> list);

    /**
     * 批量新增文件引用，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysFileReference> list);

    /**
     * 插入文件引用，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的文件引用
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysFileReference record);

    /**
     * 仅使用有值的字段插入文件引用，遇到重复键时更新相应字段。
     *
     * @param record 待写入的文件引用，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysFileReference record);


    /**
     * 将当前存储桶、用户身份、管理权限及业务读取权限写入文件访问条件。
     *
     * @param accessScope 服务端构建的文件访问范围
     * @return 补全当前用户权限的访问条件
     */
    FileAccessPojo access(FileAccessPojo accessScope);

    /**
     * 校验文件可读性后查询当前用户有权查看的业务引用。
     *
     * @param accessScope 服务端构建的文件访问范围
     * @param fileId 文件资源编号
     * @return 可见的头像和公告等引用明细
     */
    List<FileReferenceVo> references(FileAccessPojo accessScope, String fileId);

    /**
     * 替换业务对象的全部文件引用，未传内容时保留原引用。
     *
     * @param businessType 业务类型标识
     * @param businessId 业务对象编号
     * @param content 头像地址或公告正文，传 null 时不处理
     */
    void replace(String businessType, String businessId, String content);

    /**
     * 批量解除业务对象的有效文件引用，重复调用不影响已解除的记录。
     *
     * @param businessType 业务类型标识
     * @param businessIds 待解除引用的业务对象编号列表
     */
    void release(String businessType, List<String> businessIds);

    /**
     * 登记资源目录中发现的新对象，保留已有资源信息。
     *
     * @param files 同一存储桶内待登记的资源列表
     */
    void register(List<SysFileResource> files);
}

