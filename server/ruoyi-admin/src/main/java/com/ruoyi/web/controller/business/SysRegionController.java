package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.dto.SysRegionDetailDto;
import com.ruoyi.common.core.domain.dto.SysRegionListDto;
import com.ruoyi.common.core.domain.dto.SysRegionOptionsDto;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysRegionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.ruoyi.common.constant.RegionConstants.*;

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

    @PostMapping("/list")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public R<List<RegionListVo>> list(@RequestBody SysRegionListDto request) {
        return R.ok(sysRegionService.listRegions());
    }

    @PostMapping("/options")
    public R<List<RegionOptionVo>> options(@RequestBody SysRegionOptionsDto request) {
        return R.ok(sysRegionService.options());
    }

    @PostMapping("/detail")
    @PreAuthorize("@ss.hasPermi('" + QUERY + "')")
    public R<RegionDetailVo> detail(@Valid @RequestBody SysRegionDetailDto request) {
        return R.ok(sysRegionService.detail(request.getRegionCode()));
    }

    @PostMapping("/add")
    @PreAuthorize("@ss.hasPermi('" + ADD + "')")
    @Log(title = "地区管理", businessType = BusinessType.INSERT)
    public R<Void> add(@RequestBody RegionCreateDto regionCreateDto) {
        sysRegionService.addRegion(regionCreateDto);
        return R.ok();
    }

    @PostMapping("/edit")
    @PreAuthorize("@ss.hasPermi('" + EDIT + "')")
    @Log(title = "地区管理", businessType = BusinessType.UPDATE)
    public R<Void> edit(@RequestBody RegionEditDto regionEditDto) {
        sysRegionService.editRegion(regionEditDto);
        return R.ok();
    }

    @PostMapping("/status")
    @PreAuthorize("@ss.hasPermi('" + STATUS + "')")
    @Log(title = "地区启停", businessType = BusinessType.UPDATE)
    public R<Void> changeStatus(@RequestBody RegionStatusDto regionStatusDto) {
        sysRegionService.changeStatus(regionStatusDto);
        return R.ok();
    }
}
