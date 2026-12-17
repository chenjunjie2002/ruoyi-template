package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ReUtil;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import static com.ruoyi.common.constant.RegionConstants.*;

@UtilityClass
public class SysRegionServiceImplFacility {
    public void checkCode(String code, String submittedCode) {
        if (!ReUtil.isMatch(CODE, code)) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
        if (submittedCode != null && !code.equals(submittedCode)) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_IMMUTABLE);
        }
    }

    public void checkParent(SysRegion region, SysRegion parent) {
        if (region.getRegionLevel() == PROVINCE) {
            if (!ROOT.equals(region.getParentCode())) {
                throw new ServiceException(ErrorCodeEnums.REGION_PROVINCE_HAS_PARENT);
            }
            return;
        }
        if (parent == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_NOT_FOUND);
        }
        // 每条边严格从低级别指向高级别，允许省直管区县，不允许自引用或环。
        if (region.getRegionCode().equals(region.getParentCode())
                || parent.getRegionLevel() >= region.getRegionLevel()) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_LEVEL_INVALID);
        }
    }
}
