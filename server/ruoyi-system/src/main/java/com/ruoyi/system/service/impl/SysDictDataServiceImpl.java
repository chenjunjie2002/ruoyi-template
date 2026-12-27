package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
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

import static com.ruoyi.common.constant.ChangeLogConstants.*;

@Service
@RequiredArgsConstructor
public class SysDictDataServiceImpl extends ServiceImpl<SysDictDataMapper, SysDictData> implements ISysDictDataService {
    private final SysDictTypeMapper dictTypeMapper;

    @Override
    public List<SysDictData> selectDictDataList(SysDictDataQueryPojo query) {
        return baseMapper.selectDictDataList(query, null);
    }

    @Override
    public IPage<SysDictData> selectDictDataList(SysDictDataQueryPojo query, IPage<SysDictData> page) {
        return page.setRecords(baseMapper.selectDictDataList(query, page));
    }

    @Override
    public String selectDictLabel(String dictType, String dictValue) {
        return baseMapper.selectDictLabel(dictType, dictValue);
    }

    @Override
    public SysDictData selectDictDataById(String dictCode) {
        return baseMapper.selectDictDataById(dictCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = DICT, objectType = DATA, action = DELETE)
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

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = DICT, objectType = DATA, action = CREATE, idField = SysDictData.Fields.id)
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

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = DICT, objectType = DATA, action = UPDATE, idField = SysDictData.Fields.id)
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

    private void checkUnique(SysDictData data, boolean create) {
        SysDictData existing = lambdaQuery().select(SysDictData::getId)
                .eq(SysDictData::getSysDictTypeId, data.getSysDictTypeId())
                .eq(SysDictData::getDictValue, data.getDictValue()).one();
        SysDictDataServiceImplFacility.checkUnique(data, existing, create);
    }

    private void refreshDictCache(List<String> types) {
        Map<String, List<SysDictData>> entries = baseMapper.selectEnabledByTypes(types, UserConstants.DICT_NORMAL)
                .stream().collect(Collectors.groupingBy(SysDictData::getDictType));
        SpringUtils.afterCommit(() -> types.forEach((String type) ->
                DictUtils.setDictCache(type, entries.getOrDefault(type, List.of()))));
    }

    @Override
    public int batchInsertOrUpdate(List<SysDictData> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysDictData> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDictData> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysDictData record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysDictData record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
