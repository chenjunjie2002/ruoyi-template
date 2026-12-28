package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DictUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysDictDataMapper;
import com.ruoyi.system.mapper.SysDictTypeMapper;
import com.ruoyi.system.service.ISysDictTypeService;
import com.ruoyi.system.service.impl.facility.SysDictTypeServiceImplFacility;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 管理字典类型及可用字典项的缓存。 */
@Service
@RequiredArgsConstructor
public class SysDictTypeServiceImpl extends ServiceImpl<SysDictTypeMapper, SysDictType> implements ISysDictTypeService {
    private final SysDictDataMapper dictDataMapper;

    /**
     * 按条件查询全部字典类型，用于导出等不分页的场景。
     *
     * @param query 字典类型筛选条件
     * @return 匹配的字典类型列表
     */
    @Override
    public List<SysDictType> selectDictTypeList(SysDictTypeQueryPojo query) {
        return baseMapper.selectDictTypeList(query, null);
    }

    /**
     * 分页查询字典类型。
     *
     * @param query 字典类型筛选条件
     * @param page 请求页码和每页条数
     * @return 填入字典类型列表和总数的分页对象
     */
    @Override
    public IPage<SysDictType> selectDictTypeList(SysDictTypeQueryPojo query, IPage<SysDictType> page) {
        return page.setRecords(baseMapper.selectDictTypeList(query, page));
    }

    /** 服务初始化时加载各类型的可用字典项。 */
    @PostConstruct
    public void init() {
        loadingDictCache();
    }

    /**
     * 读取所有未删除的字典类型。
     *
     * @return 按主键升序排列的字典类型列表
     */
    @Override
    public List<SysDictType> selectDictTypeAll() {
        return lambdaQuery().orderByAsc(SysDictType::getId).list();
    }

    /**
     * 优先从缓存读取指定类型下的启用字典项，未命中时查询数据库。
     *
     * @param dictType 字典类型标识
     * @return 启用的字典项，无可用项时为空列表
     */
    @Override
    public List<SysDictData> selectDictDataByType(String dictType) {
        List<SysDictData> cached = DictUtils.getDictCache(dictType);
        if (cached != null) {
            return cached;
        }
        List<SysDictData> entries = dictDataMapper.selectEnabledByTypes(List.of(dictType), EnableStatus.NORMAL.getValue());
        if (!entries.isEmpty()) {
            DictUtils.setDictCache(entries.getFirst().getDictType(), entries);
        }
        return entries;
    }

    /**
     * 根据字典类型主键查询类型资料。
     *
     * @param dictId 字典类型主键
     * @return 字典类型，不存在时返回 null
     */
    @Override
    public SysDictType selectDictTypeById(String dictId) {
        return baseMapper.selectById(dictId);
    }

    /**
     * 根据字典类型标识查询类型资料。
     *
     * @param dictType 字典类型标识
     * @return 字典类型，不存在时返回 null
     */
    @Override
    public SysDictType selectDictTypeByType(String dictType) {
        return lambdaQuery().eq(SysDictType::getDictType, dictType).one();
    }

    /**
     * 锁定并批量逻辑删除未被字典项引用的类型，提交后清除相关缓存。
     *
     * @param dictIds 字典类型主键数组
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DICT, action = ChangeAction.DELETE)
    public void deleteDictTypeByIds(String[] dictIds) {
        List<String> ids = Arrays.stream(dictIds).distinct().sorted().toList();
        // 先锁定类型，防止与添加、移动字典数据并发时出现孤立引用。
        List<SysDictType> types = baseMapper.lockByIds(ids);
        if (ids.isEmpty() || types.size() != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        List<SysDictData> used = new LambdaQueryChainWrapper<SysDictData>(dictDataMapper)
                .select(SysDictData::getSysDictTypeId).in(SysDictData::getSysDictTypeId, ids)
                .groupBy(SysDictData::getSysDictTypeId).list();
        SysDictTypeServiceImplFacility.checkRemovable(types, used);
        if (baseMapper.deleteDictTypeByIds(types, SecurityUtils.getUsername()) != types.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SpringUtils.afterCommit(() -> types.forEach((SysDictType type) -> DictUtils.removeDictCache(type.getDictType())));
    }

    /** 按类型汇总全部启用的字典项并写入缓存。 */
    @Override
    public void loadingDictCache() {
        SysDictDataQueryPojo query = new SysDictDataQueryPojo().setStatus(EnableStatus.NORMAL.getValue());
        Map<String, List<SysDictData>> dictData = dictDataMapper.selectDictDataList(query, null).stream()
                .collect(Collectors.groupingBy(SysDictData::getDictType));
        dictData.forEach(DictUtils::setDictCache);
    }

    /** 清除全部字典选项缓存。 */
    @Override
    public void clearDictCache() {
        DictUtils.clearDictCache();
    }

    /** 清除字典缓存后重新加载全部启用的字典项。 */
    @Override
    public void resetDictCache() {
        clearDictCache();
        loadingDictCache();
    }

    /**
     * 校验标识唯一性并新增字典类型，提交后清除对应缓存。
     *
     * @param dict 待新增的字典类型
     * @return 新增成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DICT, action = ChangeAction.CREATE,
            idField = SysDictType.Fields.id)
    public int insertDictType(SysDictType dict) {
        SysDictTypeServiceImplFacility.checkUnique(dict, selectDictTypeByType(dict.getDictType()), true);
        try {
            if (baseMapper.insert(dict) != 1) {
                throw new ServiceException(ErrorCodeEnums.FAIL);
            }
        } catch (DuplicateKeyException e) {
            throw SysDictTypeServiceImplFacility.duplicate(dict, true);
        }
        SpringUtils.afterCommit(() -> DictUtils.removeDictCache(dict.getDictType()));
        return 1;
    }

    /**
     * 校验标识和版本后更新字典类型，更名时维持原主键关联并调整缓存。
     *
     * @param dict 包含主键和原版本号的字典类型
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DICT, action = ChangeAction.UPDATE,
            idField = SysDictType.Fields.id)
    public int updateDictType(SysDictType dict) {
        SysDictType original = baseMapper.selectById(dict.getId());
        if (original == null || !original.getVersion().equals(dict.getVersion())) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SysDictTypeServiceImplFacility.checkUnique(dict, selectDictTypeByType(dict.getDictType()), false);
        try {
            if (baseMapper.updateById(dict) != 1) {
                throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
            }
        } catch (DuplicateKeyException e) {
            throw SysDictTypeServiceImplFacility.duplicate(dict, false);
        }
        // 字典数据使用类型主键。改名只替换缓存键，关联数据无需重写。
        if (!original.getDictType().equals(dict.getDictType())) {
            List<SysDictData> values = dictDataMapper.selectEnabledByTypes(List.of(dict.getDictType()), EnableStatus.NORMAL.getValue());
            SpringUtils.afterCommit(() -> {
                DictUtils.removeDictCache(original.getDictType());
                DictUtils.setDictCache(dict.getDictType(), values);
            });
        }
        return 1;
    }

    /**
     * 批量插入字典类型，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysDictType> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除字典类型，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的字典类型主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新字典类型，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysDictType> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增字典类型，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典类型列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDictType> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入字典类型，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的字典类型
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysDictType record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入字典类型，遇到重复键时更新相应字段。
     *
     * @param record 待写入的字典类型，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysDictType record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
