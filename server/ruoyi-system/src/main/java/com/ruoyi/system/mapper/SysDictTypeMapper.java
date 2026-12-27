package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 维护字典类型，为字典项迁移和类型删除提供行锁。 */
public interface SysDictTypeMapper extends BaseMapper<SysDictType> {
    /**
     * 按条件查询字典类型。
     *
     * @param query 字典类型筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的字典类型列表
     */
    List<SysDictType> selectDictTypeList(@Param("query") SysDictTypeQueryPojo query,
                                          @Param("page") IPage<SysDictType> page);

    /**
     * 按字典类型标识锁定未删除的类型记录。
     *
     * @param dictType 字典类型标识
     * @return 锁定的字典类型，不存在时返回 null
     */
    SysDictType lockByType(@Param("dictType") String dictType);

    /**
     * 按编号顺序锁定字典项的原类型和目标类型。
     *
     * @param sourceId 原字典类型的主键
     * @param dictType 目标字典类型标识
     * @return 迁移时需要核对的字典类型
     */
    List<SysDictType> lockForMove(@Param("sourceId") String sourceId, @Param("dictType") String dictType);

    /**
     * 按主键顺序批量锁定未删除的字典类型。
     *
     * @param ids 字典类型主键列表
     * @return 实际锁定的字典类型
     */
    List<SysDictType> lockByIds(@Param("ids") List<String> ids);

    /**
     * 按编号和版本号批量逻辑删除字典类型。
     *
     * @param records 包含主键和原版本号的类型记录
     * @param operator 执行删除的用户名
     * @return 实际删除的字典类型数
     */
    int deleteDictTypeByIds(@Param("records") List<SysDictType> records, @Param("operator") String operator);

    /**
     * 批量插入字典类型，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysDictType> list);

    /**
     * 按主键批量物理删除字典类型，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的字典类型主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新字典类型，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysDictType> list);

    /**
     * 批量新增字典类型，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysDictType> list);

    /**
     * 插入字典类型，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的字典类型
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysDictType record);

    /**
     * 仅使用有值的字段插入字典类型，遇到重复键时更新相应字段。
     *
     * @param record 待写入的字典类型，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysDictType record);
}
