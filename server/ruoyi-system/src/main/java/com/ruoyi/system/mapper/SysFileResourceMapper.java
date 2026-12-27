package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.dto.FileQueryDto;
import com.ruoyi.common.core.domain.entity.SysFileResource;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileItemVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 登记存储对象，区分文件读取范围和管理范围。 */
public interface SysFileResourceMapper extends BaseMapper<SysFileResource> {
    /**
     * 批量插入文件资源，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysFileResource> list);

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
    int updateBatch(@Param("list") List<SysFileResource> list);

    /**
     * 批量新增文件资源，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件资源列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysFileResource> list);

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
     * 批量登记存储对象，重复键保留原有资源记录。
     *
     * @param files 待登记的文件资源，不能为空
     * @return 数据库返回的受影响行数
     */
    int registerObjects(@Param("list") List<SysFileResource> files);

    /**
     * 按存储桶和对象键锁定未删除的文件资源。
     *
     * @param bucket 存储桶名称
     * @param keys 对象键列表，不能为空
     * @return 按编号排序的资源记录
     */
    List<SysFileResource> lockObjects(@Param("bucket") String bucket, @Param("keys") List<String> keys);

    /**
     * 锁定当前存储桶内可管理的文件，普通用户仅能锁定自己的文件。
     *
     * @param ids 文件资源编号列表，不能为空
     * @param access 存储桶、当前用户及管理权限
     * @return 按编号排序的可管理文件
     */
    List<SysFileResource> lockOwnedFiles(@Param("ids") List<String> ids, @Param("access") FileAccessPojo access);

    /**
     * 在允许访问的范围内分页查询文件，区分正常文件和回收站。
     *
     * @param query 文件筛选条件和查询范围
     * @param access 当前用户的文件和业务访问范围
     * @param page 请求页码和每页条数
     * @return 包含所有者、引用次数和管理权限的文件列表
     */
    List<FileItemVo> selectFiles(@Param("query") FileQueryDto query, @Param("access") FileAccessPojo access,
                                 @Param("page") IPage<FileItemVo> page);

    /**
     * 批量查询当前用户可读取且未进入回收站的文件。
     *
     * @param ids 文件资源编号列表，不能为空
     * @param access 当前用户的文件和业务访问范围
     * @return 可供访问的文件资源
     */
    List<SysFileResource> selectReadableFiles(@Param("ids") List<String> ids, @Param("access") FileAccessPojo access);
}