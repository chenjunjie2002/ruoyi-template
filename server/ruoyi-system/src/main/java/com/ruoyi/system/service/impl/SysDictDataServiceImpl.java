package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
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
import com.ruoyi.system.service.ISysDictDataService;
import com.ruoyi.system.service.impl.facility.SysDictDataServiceImplFacility;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 维护字典数据与所属类型的关联，同步更新选项缓存。 */
@Service
@RequiredArgsConstructor
public class SysDictDataServiceImpl extends ServiceImpl<SysDictDataMapper, SysDictData> implements ISysDictDataService {
    private final SysDictTypeMapper dictTypeMapper;

    /**
     * 按条件查询全部字典数据，用于导出等不分页的场景。
     *
     * @param query 字典数据筛选条件
     * @return 匹配的字典数据列表
     */
    @Override
    public List<SysDictData> selectDictDataList(SysDictDataQueryPojo query) {
        return baseMapper.selectDictDataList(query, null);
    }

    /**
     * 分页查询字典数据。
     *
     * @param query 字典数据筛选条件
     * @param page 请求页码和每页条数
     * @return 填入字典数据列表和总数的分页对象
     */
    @Override
    public IPage<SysDictData> selectDictDataList(SysDictDataQueryPojo query, IPage<SysDictData> page) {
        return page.setRecords(baseMapper.selectDictDataList(query, page));
    }

    /**
     * 将字典类型和存储值解析成展示标签。
     *
     * @param dictType 字典类型标识
     * @param dictValue 字典键值
     * @return 匹配的标签，未匹配时返回 null
     */
    @Override
    public String selectDictLabel(String dictType, String dictValue) {
        return baseMapper.selectDictLabel(dictType, dictValue);
    }

    /**
     * 按字典项编号查询字典数据。
     *
     * @param dictCode 字典项编号
     * @return 字典数据，不存在时返回 null
     */
    @Override
    public SysDictData selectDictDataById(String dictCode) {
        return baseMapper.selectDictDataById(dictCode);
    }

    /**
     * 锁定所属类型后按版本批量逻辑删除字典项，提交后刷新相关缓存。
     *
     * @param dictCodes 字典项编号数组
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DATA, action = ChangeAction.DELETE)
    public void deleteDictDataByIds(String[] dictCodes) {
        List<String> ids = Arrays.stream(dictCodes).distinct().toList();
        List<SysDictData> records = baseMapper.selectByIdsWithType(ids);
        if (ids.isEmpty() || records.size() != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        List<String> typeIds = records.stream().map(SysDictData::getSysDictTypeId).distinct().sorted().toList();
        List<SysDictType> types = dictTypeMapper.lockByIds(typeIds);
        if (types.size() != typeIds.size()
                || baseMapper.deleteDictDataByIds(records, SecurityUtils.getUsername()) != records.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        refreshDictCache(types.stream().map(SysDictType::getDictType).toList());
    }

    /**
     * 锁定并绑定字典类型，校验同类型下键值唯一后新增字典项。
     *
     * @param data 包含类型标识和键值的字典数据
     * @return 新增成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DATA, action = ChangeAction.CREATE,
            idField = SysDictData.Fields.id)
    public int insertDictData(SysDictData data) {
        SysDictType type = dictTypeMapper.lockByType(data.getDictType());
        SysDictDataServiceImplFacility.bindType(data, type);
        checkUnique(data, true);
        try {
            if (baseMapper.insert(data) != 1) {
                throw new ServiceException(ErrorCodeEnums.FAIL);
            }
        } catch (DuplicateKeyException e) {
            throw SysDictDataServiceImplFacility.duplicate(data, true);
        }
        refreshDictCache(List.of(type.getDictType()));
        return 1;
    }

    /**
     * 按版本修改字典项，跨类型移动时同时刷新原类型和新类型的缓存。
     *
     * @param data 包含目标类型和原版本号的字典数据
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = ChangeSource.DICT, objectType = ChangeObjectType.DATA, action = ChangeAction.UPDATE,
            idField = SysDictData.Fields.id)
    public int updateDictData(SysDictData data) {
        SysDictData original = baseMapper.selectById(data.getId());
        if (original == null || !original.getVersion().equals(data.getVersion())) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        // 支持跨类型移动。固定加锁顺序，提交后同时刷新原类型和新类型。
        List<SysDictType> types = dictTypeMapper.lockForMove(original.getSysDictTypeId(), data.getDictType());
        SysDictType target = types.stream()
                .filter((SysDictType type) -> type.getDictType().equals(data.getDictType()))
                .findFirst().orElse(null);
        SysDictDataServiceImplFacility.bindType(data, target);
        checkUnique(data, false);
        try {
            if (baseMapper.updateById(data) != 1) {
                throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
            }
        } catch (DuplicateKeyException e) {
            throw SysDictDataServiceImplFacility.duplicate(data, false);
        }
        refreshDictCache(types.stream().map(SysDictType::getDictType).toList());
        return 1;
    }

    /**
     * 校验字典键值在所属类型下唯一，编辑时排除当前记录。
     *
     * @param data 已绑定字典类型主键的字典数据
     * @param create 是否为新增操作
     */
    private void checkUnique(SysDictData data, boolean create) {
        SysDictData existing = lambdaQuery().select(SysDictData::getId)
                .eq(SysDictData::getSysDictTypeId, data.getSysDictTypeId())
                .eq(SysDictData::getDictValue, data.getDictValue()).one();
        SysDictDataServiceImplFacility.checkUnique(data, existing, create);
    }

    /**
     * 按类型汇总启用的字典项，提交后刷新缓存，无可用项时写入空列表。
     *
     * @param types 待刷新的字典类型标识列表
     */
    private void refreshDictCache(List<String> types) {
        Map<String, List<SysDictData>> entries = baseMapper.selectEnabledByTypes(types, EnableStatus.NORMAL.getValue())
                .stream().collect(Collectors.groupingBy(SysDictData::getDictType));
        SpringUtils.afterCommit(() -> types.forEach((String type) ->
                DictUtils.setDictCache(type, entries.getOrDefault(type, List.of()))));
    }

    /**
     * 批量插入字典数据，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysDictData> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除字典数据，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的字典数据主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新字典数据，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysDictData> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增字典数据，空值字段使用数据库列的默认值。
     *
     * @param list 非空的字典数据列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDictData> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入字典数据，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的字典数据
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysDictData record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入字典数据，遇到重复键时更新相应字段。
     *
     * @param record 待写入的字典数据，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysDictData record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
