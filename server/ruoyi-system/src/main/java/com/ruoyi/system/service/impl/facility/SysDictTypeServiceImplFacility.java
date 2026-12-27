package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysDictTypeServiceImplFacility {
    public void checkUnique(SysDictType dict, SysDictType existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(dict.getId()))) {
            throw duplicate(dict, create);
        }
    }

    public ServiceException duplicate(SysDictType dict, boolean create) {
        String action = create ? "新增" : "修改";
        return new ServiceException(action + "字典'" + dict.getDictName() + "'失败，字典类型已存在",
                ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }

    public void checkRemovable(List<SysDictType> types, List<SysDictData> used) {
        if (!used.isEmpty()) {
            String type = used.getFirst().getSysDictTypeId();
            String name = types.stream().filter((SysDictType item) -> type.equals(item.getId()))
                    .map(SysDictType::getDictName).findFirst().orElse(type);
            throw new ServiceException(name + "已分配，不能删除", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
        }
    }
}
