package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;

import java.util.List;

/**
 * 维护字典数据与所属类型的关联，同步更新选项缓存。
 *
 * @author ruoyi
 */
public interface ISysDictDataService extends IService<SysDictData> {
    /**
     * 按条件查询全部字典数据，用于导出等不分页的场景。
     *
     * @param dictData 字典数据筛选条件
     * @return 匹配的字典数据列表
     */
    public List<SysDictData> selectDictDataList(SysDictDataQueryPojo dictData);

    /**
     * 分页查询字典数据。
     *
     * @param dictData 字典数据筛选条件
     * @param page 请求页码和每页条数
     * @return 填入字典数据列表和总数的分页对象
     */
    public IPage<SysDictData> selectDictDataList(SysDictDataQueryPojo dictData, IPage<SysDictData> page);

    /**
     * 将字典类型和存储值解析成展示标签。
     *
     * @param dictType 字典类型标识
     * @param dictValue 字典键值
     * @return 匹配的标签，未匹配时返回 null
     */
    public String selectDictLabel(String dictType, String dictValue);

    /**
     * 按字典项编号查询字典数据。
     *
     * @param dictCode 字典项编号
     * @return 字典数据，不存在时返回 null
     */
    public SysDictData selectDictDataById(String dictCode);

    /**
     * 锁定所属类型后按版本批量逻辑删除字典项，提交后刷新相关缓存。
     *
     * @param dictCodes 字典项编号数组
     */
    public void deleteDictDataByIds(String[] dictCodes);

    /**
     * 锁定并绑定字典类型，校验同类型下键值唯一后新增字典项。
     *
     * @param dictData 包含类型标识和键值的字典数据
     * @return 新增成功时返回 1
     */
    public int insertDictData(SysDictData dictData);

    /**
     * 按版本修改字典项，跨类型移动时同时刷新原类型和新类型的缓存。
     *
     * @param dictData 包含目标类型和原版本号的字典数据
     * @return 更新成功时返回 1
     */
    public int updateDictData(SysDictData dictData);

    /**
     * 批量插入字典数据，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysDictData> list);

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
    int updateBatch(List<SysDictData> list);

    /**
     * 批量新增字典数据，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysDictData> list);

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
