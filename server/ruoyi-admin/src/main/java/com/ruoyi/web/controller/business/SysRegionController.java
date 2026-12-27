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
 * 地区管理
 * 维护行政区划层级、中心坐标和启停状态。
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

    /**
     * 查询行政区划列表
     * 返回地区管理页所需的全部节点，按上级代码组织层级。需要 system:region:list 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 含版本号与维护信息的地区列表
     */
    @PostMapping("/list")
    @PreAuthorize("@ss.hasPermi('" + LIST + "')")
    public R<List<RegionListVo>> list(@RequestBody SysRegionListDto request) {
        return R.ok(sysRegionService.listRegions());
    }

    /**
     * 获取地区选项
     * 提供地址选择所需的层级和状态，保留停用节点供已有地址回显。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 未分页的地区选项列表
     */
    @PostMapping("/options")
    public R<List<RegionOptionVo>> options(@RequestBody SysRegionOptionsDto request) {
        return R.ok(sysRegionService.options());
    }

    /**
     * 获取地区详情
     * 使用六位行政区划代码定位地区。需要 system:region:query 权限。
     *
     * @param request 行政区划代码
     * @return 地区配置及版本号
     */
    @PostMapping("/detail")
    @PreAuthorize("@ss.hasPermi('" + QUERY + "')")
    public R<RegionDetailVo> detail(@Valid @RequestBody SysRegionDetailDto request) {
        return R.ok(sysRegionService.detail(request.getRegionCode()));
    }

    /**
     * 新增地区
     * 区划代码须唯一，新增节点的上级路径须可用。中心经纬度需同时填写或同时留空。需要 system:region:add 权限。
     *
     * @param regionCreateDto 区划代码、名称、层级、上级、排序及状态
     * @return 地区创建结果
     */
    @PostMapping("/add")
    @PreAuthorize("@ss.hasPermi('" + ADD + "')")
    @Log(title = "地区管理", businessType = BusinessType.INSERT)
    public R<Void> add(@RequestBody RegionCreateDto regionCreateDto) {
        sysRegionService.addRegion(regionCreateDto);
        return R.ok();
    }

    /**
     * 修改地区
     * 区划代码用于定位原记录，不可修改。中心经纬度须同时提交或同时清空。需要 system:region:edit 权限。
     *
     * @param regionEditDto 原区划代码、版本号及地区资料
     * @return 地区修改结果
     */
    @PostMapping("/edit")
    @PreAuthorize("@ss.hasPermi('" + EDIT + "')")
    @Log(title = "地区管理", businessType = BusinessType.UPDATE)
    public R<Void> edit(@RequestBody RegionEditDto regionEditDto) {
        sysRegionService.editRegion(regionEditDto);
        return R.ok();
    }

    /**
     * 启用或停用地区
     * 按区划代码和版本号更新单个节点的状态。需要 system:region:status 权限。
     *
     * @param regionStatusDto 区划代码、目标状态及版本号
     * @return 地区状态更新结果
     */
    @PostMapping("/status")
    @PreAuthorize("@ss.hasPermi('" + STATUS + "')")
    @Log(title = "地区启停", businessType = BusinessType.UPDATE)
    public R<Void> changeStatus(@RequestBody RegionStatusDto regionStatusDto) {
        sysRegionService.changeStatus(regionStatusDto);
        return R.ok();
    }
}
