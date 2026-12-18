package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.utils.DictUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysDictDataMapper;
import com.ruoyi.system.service.ISysDictDataService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 字典 业务层处理
 *
 * @author ruoyi
 */
@Service
public class SysDictDataServiceImpl extends ServiceImpl<SysDictDataMapper, SysDictData> implements ISysDictDataService {
    @Autowired
    private SysDictDataMapper dictDataMapper;

    /**
     * 根据条件分页查询字典数据
     *
     * @param dictData 字典数据信息
     * @return 字典数据集合信息
     */
    @Override
    public List<SysDictData> selectDictDataList(SysDictData dictData) {
        return dictDataMapper.selectDictDataList(dictData);
    }

    /**
     * 根据字典类型和字典键值查询字典数据信息
     *
     * @param dictType  字典类型
     * @param dictValue 字典键值
     * @return 字典标签
     */
    @Override
    public String selectDictLabel(String dictType, String dictValue) {
        return dictDataMapper.selectDictLabel(dictType, dictValue);
    }

    /**
     * 根据字典数据ID查询信息
     *
     * @param dictCode 字典数据ID
     * @return 字典数据
     */
    @Override
    public SysDictData selectDictDataById(String dictCode) {
        return dictDataMapper.selectDictDataById(dictCode);
    }

    /**
     * 校验字典数据在同类型内是否唯一（字典值类型内唯一）
     *
     * @param dictData 字典数据信息
     * @return 结果
     */
    @Override
    public boolean checkDictDataUnique(SysDictData dictData) {
        String dictCode = dictData.getDictCode();
        SysDictData data = dictDataMapper.checkDictDataUnique(dictData);
        if (StringUtils.isNotNull(data) && !data.getDictCode().equals(dictCode)) {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 批量删除字典数据信息
     *
     * @param dictCodes 需要删除的字典数据ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DICT, objectType = DATA, action = DELETE)
    public void deleteDictDataByIds(String[] dictCodes) {
        List<String> types = lambdaQuery().select(SysDictData::getDictType).in(SysDictData::getDictCode, dictCodes)
                .groupBy(SysDictData::getDictType).list().stream().map(SysDictData::getDictType).toList();
        dictDataMapper.deleteDictDataByIds(dictCodes);
        refreshDictCache(types);
    }

    /**
     * 新增保存字典数据信息
     *
     * @param data 字典数据信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DICT, objectType = DATA, action = CREATE, idField = SysDictData.Fields.dictCode)
    public int insertDictData(SysDictData data) {
        data.setDictCode(IdWorker.getIdStr());
        int row = dictDataMapper.insertDictData(data);
        if (row > 0) {
            refreshDictCache(List.of(data.getDictType()));
        }
        return row;
    }

    /**
     * 修改保存字典数据信息
     *
     * @param data 字典数据信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = DICT, objectType = DATA, action = UPDATE, idField = SysDictData.Fields.dictCode)
    public int updateDictData(SysDictData data) {
        SysDictData old = dictDataMapper.selectDictDataById(data.getDictCode());
        int row = dictDataMapper.updateDictData(data);
        if (row > 0) {
            refreshDictCache(old != null && !StringUtils.equals(data.getDictType(), old.getDictType())
                    ? List.of(old.getDictType(), data.getDictType()) : List.of(data.getDictType()));
        }
        return row;
    }

    /** 导出等调用直接读取字典缓存，批量删除或更换类型时也要保留未删除的条目。 */
    private void refreshDictCache(List<String> types) {
        if (types.isEmpty()) {
            return;
        }
        Map<String, List<SysDictData>> values = lambdaQuery().in(SysDictData::getDictType, types)
                .eq(SysDictData::getStatus, UserConstants.DICT_NORMAL).orderByAsc(SysDictData::getDictSort)
                .list().stream().collect(Collectors.groupingBy(SysDictData::getDictType));
        SpringUtils.afterCommit(() -> types.forEach(type -> {
            if (values.containsKey(type)) {
                DictUtils.setDictCache(type, values.get(type));
            } else {
                DictUtils.removeDictCache(type);
            }
        }));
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
