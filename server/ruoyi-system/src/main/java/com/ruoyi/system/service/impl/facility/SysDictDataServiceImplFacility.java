package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

/** 校验同一字典类型下的键值并绑定类型主键。 */
@UtilityClass
public class SysDictDataServiceImplFacility {
    /**
     * 校验同一字典类型内的键值唯一，编辑时排除当前字典项。
     *
     * @param data 待写入的字典项
     * @param existing 同类型同键值的已有记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 该字典类型下已有相同键值
     */
    public void checkUnique(SysDictData data, SysDictData existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(data.getId()))) {
            throw duplicate(data, create);
        }
    }

    /**
     * 构造字典键值冲突的业务异常。
     *
     * @param data 发生冲突的字典项
     * @param create 是否为新增操作
     * @return 含操作名称和重复键值的异常
     */
    public ServiceException duplicate(SysDictData data, boolean create) {
        String action = create ? "新增" : "修改";
        return new ServiceException(action + "字典数据'" + data.getDictValue() + "'失败，字典值在该字典类型内已存在",
                ErrorCodeEnums.INVALID_ARGUMENT.getValue());
    }

    /**
     * 核对字典类型标识并将对应主键写入字典项。
     *
     * @param data 待绑定的字典项
     * @param type 已锁定的目标字典类型
     * @throws ServiceException 类型不存在或其标识不匹配
     */
    public void bindType(SysDictData data, SysDictType type) {
        if (type == null || !type.getDictType().equals(data.getDictType())) {
            throw new ServiceException("请选择有效的字典类型", ErrorCodeEnums.INVALID_ARGUMENT.getValue());
        }
        data.setSysDictTypeId(type.getId());
    }
}
