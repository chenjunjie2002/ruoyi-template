package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysFileReference;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.vo.FileReferenceVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 维护文件资源与业务对象的引用，按访问权限读取引用明细。 */
public interface SysFileReferenceMapper extends BaseMapper<SysFileReference> {
    /**
     * 批量插入文件引用，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysFileReference> list);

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
    int updateBatch(@Param("list") List<SysFileReference> list);

    /**
     * 批量新增文件引用，空值字段使用数据库列的默认值。
     *
     * @param list 非空的文件引用列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysFileReference> list);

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
     * 批量登记文件与业务对象的引用，恢复已删除的相同关联。
     *
     * @param references 文件引用记录，不能为空
     * @return 数据库返回的受影响行数
     */
    int linkObjects(@Param("list") List<SysFileReference> references);

    /**
     * 按访问权限查询文件对应的头像和公告等业务引用。
     *
     * @param fileId 文件资源编号
     * @param access 当前用户的文件和业务访问范围
     * @return 允许查看的文件引用明细
     */
    List<FileReferenceVo> selectReferences(@Param("fileId") String fileId, @Param("access") FileAccessPojo access);

}