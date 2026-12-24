package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysDictTypeServiceImplFacility {
    public void checkUnique(SysDictType dict, SysDictType existing, boolean create) {
        if (existing != null && (create || !existing.getDictId().equals(dict.getDictId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "字典'" + dict.getDictName() + "'失败，字典类型已存在");
        }
    }

    public void checkRemovable(List<SysDictType> types, List<SysDictData> used) {
        if (!used.isEmpty()) {
            String type = used.get(0).getDictType();
            String name = types.stream().filter(item -> type.equals(item.getDictType()))
                    .map(SysDictType::getDictName).findFirst().orElse(type);
            throw new ServiceException(String.format("%1$s已分配,不能删除", name));
        }
    }
}
