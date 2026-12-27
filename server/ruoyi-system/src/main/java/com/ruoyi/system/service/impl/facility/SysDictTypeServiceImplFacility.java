package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

/** 校验字典类型标识的唯一性和删除限制。 */
@UtilityClass
public class SysDictTypeServiceImplFacility {
    /**
     * 校验字典类型标识唯一，编辑时排除当前类型。
     *
     * @param dict 待写入的字典类型
     * @param existing 同标识的已有记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 该标识已由其他类型使用
     */
    public void checkUnique(SysDictType dict, SysDictType existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(dict.getId()))) {
            throw duplicate(dict, create);
        }
    }

    /**
     * 构造字典类型标识冲突的业务异常。
     *
     * @param dict 发生冲突的字典类型
     * @param create 是否为新增操作
     * @return 含操作和字典名称的异常
     */
    public ServiceException duplicate(SysDictType dict, boolean create) {
        String action = create ? "新增" : "修改";
        return new ServiceException(action + "字典'" + dict.getDictName() + "'失败，字典类型已存在",
                ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }

    /**
     * 删除字典类型前确认没有字典项引用。
     *
     * @param types 待删除的字典类型
     * @param used 仍引用这些类型的字典项
     * @throws ServiceException 至少一个类型已被引用
     */
    public void checkRemovable(List<SysDictType> types, List<SysDictData> used) {
        if (!used.isEmpty()) {
            String type = used.getFirst().getSysDictTypeId();
            String name = types.stream().filter((SysDictType item) -> type.equals(item.getId()))
                    .map(SysDictType::getDictName).findFirst().orElse(type);
            throw new ServiceException(name + "已分配，不能删除", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
        }
    }
}
