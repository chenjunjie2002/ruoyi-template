package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 按所属字典类型查询、维护字典项和展示标签。 */
public interface SysDictDataMapper extends BaseMapper<SysDictData> {
    /**
     * 按条件查询字典数据。
     *
     * @param query 字典数据筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的字典数据列表
     */
    List<SysDictData> selectDictDataList(@Param("query") SysDictDataQueryPojo query,
                                          @Param("page") IPage<SysDictData> page);

    /**
     * 按字典项编号查询字典数据和所属类型信息。
     *
     * @param dictCode 字典项编号
     * @return 字典数据，不存在时返回 null
     */
    SysDictData selectDictDataById(@Param("dictCode") String dictCode);

    /**
     * 按字典类型和存储值查询展示标签。
     *
     * @param dictType 字典类型标识
     * @param dictValue 字典键值
     * @return 对应的字典标签，未匹配时返回 null
     */
    String selectDictLabel(@Param("dictType") String dictType, @Param("dictValue") String dictValue);

    /**
     * 批量读取字典项及其所属字典类型。
     *
     * @param ids 字典项编号列表
     * @return 包含所属类型信息的字典项
     */
    List<SysDictData> selectByIdsWithType(@Param("ids") List<String> ids);

    /**
     * 批量读取指定类型和状态的字典项，供构建选项缓存。
     *
     * @param types 字典类型标识列表
     * @param status 需要读取的状态编码
     * @return 按字典排序值及编号排列的字典项
     */
    List<SysDictData> selectEnabledByTypes(@Param("types") List<String> types, @Param("status") String status);

    /**
     * 按编号和版本号批量逻辑删除字典项。
     *
     * @param records 包含编号和原版本号的字典项
     * @param operator 执行删除的用户名
     * @return 实际删除的字典项数
     */
    int deleteDictDataByIds(@Param("records") List<SysDictData> records, @Param("operator") String operator);

    /**
     * 批量插入字典数据，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysDictData> list);

    /**
     * 按主键批量物理删除字典数据，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的字典数据主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新字典数据，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysDictData> list);

    /**
     * 批量新增字典数据，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysDictData> list);

    /**
     * 插入字典数据，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的字典数据
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysDictData record);

    /**
     * 仅使用有值的字段插入字典数据，遇到重复键时更新相应字段。
     *
     * @param record 待写入的字典数据，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysDictData record);
}
