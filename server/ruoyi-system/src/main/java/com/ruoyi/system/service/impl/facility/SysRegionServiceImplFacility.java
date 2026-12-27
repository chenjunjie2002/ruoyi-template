package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ReUtil;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.Set;

import static com.ruoyi.common.constant.RegionConstants.*;

@UtilityClass
public class SysRegionServiceImplFacility {
    // 三种地区写操作共用注解校验。编号错误优先返回对应业务码。
    public <T> void checkParameters(Validator validator, T dto) {
        Set<ConstraintViolation<T>> errors = validator.validate(dto);
        if (errors.isEmpty()) {
            return;
        }
        if (errors.stream().anyMatch((ConstraintViolation<T> error) ->
                RegionCreateDto.Fields.regionCode.equals(error.getPropertyPath().toString()))) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
        throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT).setMessage(errors.iterator().next().getMessage());
    }

    public void checkCenter(SysRegion region) {
        if ((region.getCenterLongitude() == null) != (region.getCenterLatitude() == null)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT).setMessage("中心经度和纬度须同时填写或同时清空");
        }
    }

    public void checkCode(String code) {
        if (code == null || !ReUtil.isMatch(CODE, code)) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
    }

    public SysRegion requireRegion(SysRegion region) {
        if (region == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_NOT_FOUND);
        }
        return region;
    }

    /** 校验当前行、父行，返回本次是否修改了层级。 */
    public boolean validateHierarchy(SysRegion region, List<SysRegion> rows, boolean create) {
        String code = region.getId();
        SysRegion current = rows.stream().filter((SysRegion r) -> code.equals(r.getId())).findFirst().orElse(null);
        if (create && current != null) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_EXISTS);
        }
        if (!create) {
            requireRegion(current);
        }
        SysRegion parent = rows.stream().filter((SysRegion r) -> region.getSysRegionId().equals(r.getId())).findFirst().orElse(null);
        checkParent(region, parent);
        // 停用路径仍可用于原有记录的回显、改名，不允许后续新增或迁入。
        if (parent != null && (current == null || !parent.getId().equals(current.getSysRegionId()))) {
            boolean activePath = ROOT.equals(parent.getSysRegionId()) || rows.stream()
                    .anyMatch((SysRegion row) -> row.getId().equals(parent.getSysRegionId()) && ENABLED.equals(row.getStatus()));
            if (!ENABLED.equals(parent.getStatus()) || !activePath) {
                throw new ServiceException(ErrorCodeEnums.REGION_PARENT_NOT_FOUND).setMessage("上级地区已停用，请重新选择");
            }
        }
        return current != null && !current.getRegionLevel().equals(region.getRegionLevel());
    }

    public void checkChildLevel(boolean conflict) {
        if (conflict) {
            throw new ServiceException(ErrorCodeEnums.REGION_CHILD_LEVEL_CONFLICT);
        }
    }

    private void checkParent(SysRegion region, SysRegion parent) {
        if (region.getRegionLevel() == PROVINCE) {
            if (!ROOT.equals(region.getSysRegionId())) {
                throw new ServiceException(ErrorCodeEnums.REGION_PROVINCE_HAS_PARENT);
            }
            return;
        }
        if (parent == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_NOT_FOUND);
        }
        // 每条边严格从低级别指向高级别，允许省直管区县，不允许自引用或环。
        if (region.getId().equals(region.getSysRegionId())
                || parent.getRegionLevel() >= region.getRegionLevel()) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_LEVEL_INVALID);
        }
    }
}
