package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

import static com.ruoyi.common.constant.RegionConstants.*;
import com.ruoyi.system.service.ISysRegionService;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;

/**
* 地区管理(system/region)表控制层
*
* @author ruoyi
*/
@RestController
@RequestMapping("/system/region")
public class SysRegionController {
    /**
    * 服务对象
    */
    @Autowired
    private ISysRegionService sysRegionService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public R<List<RegionListVo>> list() {
        return R.ok(sysRegionService.listRegions());
    }

    @GetMapping("/options")
    public R<List<RegionOptionVo>> options() {
        return R.ok(sysRegionService.options());
    }

    @GetMapping("/{code}")
    @PreAuthorize("@ss.hasPermi('" + QUERY + "')")
    public R<RegionDetailVo> detail(@PathVariable String code) {
        return R.ok(sysRegionService.detail(code));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('" + ADD + "')")
    @Log(title = "地区管理", businessType = BusinessType.INSERT)
    public R<Void> add(@Valid @RequestBody RegionCreateDto regionCreateDto, BindingResult validation) {
        checkParameters(validation);
        sysRegionService.addRegion(regionCreateDto);
        return R.ok();
    }

    @PutMapping("/{code}")
    @PreAuthorize("@ss.hasPermi('" + EDIT + "')")
    @Log(title = "地区管理", businessType = BusinessType.UPDATE)
    public R<Void> edit(@PathVariable String code, @Valid @RequestBody RegionEditDto regionEditDto, BindingResult validation) {
        checkParameters(validation);
        sysRegionService.editRegion(code, regionEditDto);
        return R.ok();
    }

    @PutMapping("/{code}/status")
    @PreAuthorize("@ss.hasPermi('" + STATUS + "')")
    @Log(title = "地区启停", businessType = BusinessType.UPDATE)
    public R<Void> changeStatus(@PathVariable String code, @Valid @RequestBody RegionStatusDto regionStatusDto, BindingResult validation) {
        checkParameters(validation);
        sysRegionService.changeStatus(code, regionStatusDto);
        return R.ok();
    }

    // 只为已接入业务码的地区接口转换注解校验结果，其他接口的参数响应保持原样。
    private void checkParameters(BindingResult validation) {
        if (!validation.hasErrors()) {
            return;
        }
        if (validation.hasFieldErrors(SysRegion.Fields.regionCode)) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
        throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT)
                .setMessage(validation.getAllErrors().get(0).getDefaultMessage());
    }
}
