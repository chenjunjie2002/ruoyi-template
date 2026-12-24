package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.GenConstants;
import com.ruoyi.common.core.domain.entity.GenTable;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

@UtilityClass
public class GenTableServiceImplFacility {

    public void validateEdit(GenTable table) {
        if (GenConstants.TPL_TREE.equals(table.getTplCategory())) {
            if (StrUtil.isBlank(MapUtil.getStr(table.getParams(), GenConstants.TREE_CODE))) {
                throw new ServiceException("树编码字段不能为空");
            }
            if (StrUtil.isBlank(MapUtil.getStr(table.getParams(), GenConstants.TREE_PARENT_CODE))) {
                throw new ServiceException("树父编码字段不能为空");
            }
            if (StrUtil.isBlank(MapUtil.getStr(table.getParams(), GenConstants.TREE_NAME))) {
                throw new ServiceException("树名称字段不能为空");
            }
            return;
        }
        if (!GenConstants.TPL_SUB.equals(table.getTplCategory())) {
            return;
        }
        if (StrUtil.isBlank(table.getSubTableName())) {
            throw new ServiceException("关联子表的表名不能为空");
        }
        if (StrUtil.isBlank(table.getSubTableFkName())) {
            throw new ServiceException("子表关联的外键名不能为空");
        }
    }

    public void checkOverwrite(boolean allowOverwrite) {
        if (!allowOverwrite) {
            throw new ServiceException("【系统预设】不允许生成文件覆盖到本地");
        }
    }
}
