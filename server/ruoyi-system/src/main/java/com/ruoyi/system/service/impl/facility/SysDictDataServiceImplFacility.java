package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysDictDataServiceImplFacility {
    public void checkUnique(SysDictData data, SysDictData existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(data.getId()))) {
            throw duplicate(data, create);
        }
    }

    public ServiceException duplicate(SysDictData data, boolean create) {
        String action = create ? "新增" : "修改";
        return new ServiceException(action + "字典数据'" + data.getDictValue() + "'失败，字典值在该字典类型内已存在",
                ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }

    public void bindType(SysDictData data, SysDictType type) {
        if (type == null || !type.getDictType().equals(data.getDictType())) {
            throw new ServiceException("请选择有效的字典类型", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
        }
        data.setSysDictTypeId(type.getId());
    }
}
