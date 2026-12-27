package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;

import java.util.List;

/**
 * 管理字典类型及可用字典项的缓存。
 *
 * @author ruoyi
 */
public interface ISysDictTypeService extends IService<SysDictType> {
    /**
     * 按条件查询全部字典类型，用于导出等不分页的场景。
     *
     * @param dictType 字典类型筛选条件
     * @return 匹配的字典类型列表
     */
    public List<SysDictType> selectDictTypeList(SysDictTypeQueryPojo dictType);

    /**
     * 分页查询字典类型。
     *
     * @param dictType 字典类型筛选条件
     * @param page 请求页码和每页条数
     * @return 填入字典类型列表和总数的分页对象
     */
    public IPage<SysDictType> selectDictTypeList(SysDictTypeQueryPojo dictType, IPage<SysDictType> page);

    /**
     * 读取所有未删除的字典类型。
     *
     * @return 按主键升序排列的字典类型列表
     */
    public List<SysDictType> selectDictTypeAll();

    /**
     * 优先从缓存读取指定类型下的启用字典项，未命中时查询数据库。
     *
     * @param dictType 字典类型标识
     * @return 启用的字典项，无可用项时为空列表
     */
    public List<SysDictData> selectDictDataByType(String dictType);

    /**
     * 根据字典类型主键查询类型资料。
     *
     * @param dictId 字典类型主键
     * @return 字典类型，不存在时返回 null
     */
    public SysDictType selectDictTypeById(String dictId);

    /**
     * 根据字典类型标识查询类型资料。
     *
     * @param dictType 字典类型标识
     * @return 字典类型，不存在时返回 null
     */
    public SysDictType selectDictTypeByType(String dictType);

    /**
     * 锁定并批量逻辑删除未被字典项引用的类型，提交后清除相关缓存。
     *
     * @param dictIds 字典类型主键数组
     */
    public void deleteDictTypeByIds(String[] dictIds);

    /** 按类型汇总全部启用的字典项并写入缓存。 */
    public void loadingDictCache();

    /** 清除全部字典选项缓存。 */
    public void clearDictCache();

    /** 清除字典缓存后重新加载全部启用的字典项。 */
    public void resetDictCache();

    /**
     * 校验标识唯一性并新增字典类型，提交后清除对应缓存。
     *
     * @param dictType 待新增的字典类型
     * @return 新增成功时返回 1
     */
    public int insertDictType(SysDictType dictType);

    /**
     * 校验标识和版本后更新字典类型，更名时维持原主键关联并调整缓存。
     *
     * @param dictType 包含主键和原版本号的字典类型
     * @return 更新成功时返回 1
     */
    public int updateDictType(SysDictType dictType);

    /**
     * 批量插入字典类型，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysDictType> list);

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
    int updateBatch(List<SysDictType> list);

    /**
     * 批量新增字典类型，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysDictType> list);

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
