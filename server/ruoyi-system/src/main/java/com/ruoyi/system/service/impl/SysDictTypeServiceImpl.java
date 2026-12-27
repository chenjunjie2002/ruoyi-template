package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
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

import static com.ruoyi.common.constant.ChangeLogConstants.*;

@Service
@RequiredArgsConstructor
public class SysDictTypeServiceImpl extends ServiceImpl<SysDictTypeMapper, SysDictType> implements ISysDictTypeService {
    private final SysDictDataMapper dictDataMapper;

    @Override
    public List<SysDictType> selectDictTypeList(SysDictTypeQueryPojo query) {
        return baseMapper.selectDictTypeList(query, null);
    }

    @Override
    public IPage<SysDictType> selectDictTypeList(SysDictTypeQueryPojo query, IPage<SysDictType> page) {
        return page.setRecords(baseMapper.selectDictTypeList(query, page));
    }

    @PostConstruct
    public void init() {
        loadingDictCache();
    }

    @Override
    public List<SysDictType> selectDictTypeAll() {
        return lambdaQuery().orderByAsc(SysDictType::getId).list();
    }

    @Override
    public List<SysDictData> selectDictDataByType(String dictType) {
        List<SysDictData> cached = DictUtils.getDictCache(dictType);
        if (cached != null) {
            return cached;
        }
        List<SysDictData> entries = dictDataMapper.selectEnabledByTypes(List.of(dictType), UserConstants.DICT_NORMAL);
        if (!entries.isEmpty()) {
            DictUtils.setDictCache(entries.getFirst().getDictType(), entries);
        }
        return entries;
    }

    @Override
    public SysDictType selectDictTypeById(String dictId) {
        return baseMapper.selectById(dictId);
    }

    @Override
    public SysDictType selectDictTypeByType(String dictType) {
        return lambdaQuery().eq(SysDictType::getDictType, dictType).one();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = DICT, action = DELETE)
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

    @Override
    public void loadingDictCache() {
        SysDictDataQueryPojo query = new SysDictDataQueryPojo().setStatus(UserConstants.DICT_NORMAL);
        Map<String, List<SysDictData>> dictData = dictDataMapper.selectDictDataList(query, null).stream()
                .collect(Collectors.groupingBy(SysDictData::getDictType));
        dictData.forEach(DictUtils::setDictCache);
    }

    @Override
    public void clearDictCache() {
        DictUtils.clearDictCache();
    }

    @Override
    public void resetDictCache() {
        clearDictCache();
        loadingDictCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DICT, action = CREATE, idField = SysDictType.Fields.id)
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

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @ChangeAudit(source = DICT, action = UPDATE, idField = SysDictType.Fields.id)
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
            List<SysDictData> values = dictDataMapper.selectEnabledByTypes(List.of(dict.getDictType()), UserConstants.DICT_NORMAL);
            SpringUtils.afterCommit(() -> {
                DictUtils.removeDictCache(original.getDictType());
                DictUtils.setDictCache(dict.getDictType(), values);
            });
        }
        return 1;
    }

    @Override
    public int batchInsertOrUpdate(List<SysDictType> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysDictType> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysDictType> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysDictType record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysDictType record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
