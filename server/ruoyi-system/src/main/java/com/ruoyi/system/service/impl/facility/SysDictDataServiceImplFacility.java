package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictDataServiceImplFacility {
    public void checkUnique(SysDictData data, SysDictData existing, boolean create) {
        if (existing != null && (create || !existing.getDictCode().equals(data.getDictCode()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "字典数据'" + data.getDictValue() + "'失败，字典值在该字典类型内已存在");
        }
    }
}
