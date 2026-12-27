package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysConfigConverter;
import com.ruoyi.common.core.domain.dto.SysConfigCreateDto;
import com.ruoyi.common.core.domain.dto.SysConfigDetailDto;
import com.ruoyi.common.core.domain.dto.SysConfigEditDto;
import com.ruoyi.common.core.domain.dto.SysConfigExportDto;
import com.ruoyi.common.core.domain.dto.SysConfigKeyDto;
import com.ruoyi.common.core.domain.dto.SysConfigListDto;
import com.ruoyi.common.core.domain.dto.SysConfigRefreshCacheDto;
import com.ruoyi.common.core.domain.dto.SysConfigRemoveDto;
import com.ruoyi.common.core.domain.pojo.SysConfigExportPojo;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import com.ruoyi.common.core.domain.vo.SysConfigDetailVo;
import com.ruoyi.common.core.domain.vo.SysConfigListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysConfigService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * 参数配置 信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/config")
public class SysConfigController {
    @Autowired
    private ISysConfigService configService;

    /**
     * 获取参数配置列表
     */
    @PreAuthorize("@ss.hasPermi('system:config:list')")
    @PostMapping("/list")
    public PageRes<SysConfigListVo> list(@Valid @RequestBody SysConfigListDto sysConfigListDto) {
        SysConfigQueryPojo config = SysConfigConverter.sysConfigListDtoToSysConfigQueryPojo(sysConfigListDto);
        return PageRes.from(configService.selectConfigList(config, sysConfigListDto.toPage()), SysConfigConverter::sysConfigToSysConfigListVo);
    }

    @Log(title = "参数管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:config:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysConfigExportDto sysConfigExportDto) throws IOException {
        SysConfigQueryPojo config = SysConfigConverter.sysConfigExportDtoToSysConfigQueryPojo(sysConfigExportDto);
        List<SysConfigExportPojo> rows = configService.selectConfigList(config).stream()
                .map(SysConfigConverter::sysConfigToSysConfigExportPojo).toList();
        FileUtils.writeExcel(response, "参数数据", SysConfigExportPojo.class, rows);
    }

    /**
     * 根据参数编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:config:query')")
    @PostMapping("/detail")
    public R<SysConfigDetailVo> getInfo(@Valid @RequestBody SysConfigDetailDto request) {
        return R.detail(SysConfigConverter.sysConfigToSysConfigDetailVo(configService.selectConfigById(request.getConfigId())));
    }

    /**
     * 根据参数键名查询参数值
     */
    @PostMapping("/configKey")
    public R<String> getConfigKey(@Valid @RequestBody SysConfigKeyDto request) {
        return R.ok(configService.selectConfigByKey(request.getConfigKey()));
    }

    /**
     * 新增参数配置
     */
    @PreAuthorize("@ss.hasPermi('system:config:add')")
    @Log(title = "参数管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysConfigCreateDto sysConfigCreateDto) {
        return R.changed(configService.insertConfig(SysConfigConverter.sysConfigCreateDtoToSysConfig(sysConfigCreateDto)));
    }

    /**
     * 修改参数配置
     */
    @PreAuthorize("@ss.hasPermi('system:config:edit')")
    @Log(title = "参数管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysConfigEditDto sysConfigEditDto) {
        return R.changed(configService.updateConfig(SysConfigConverter.sysConfigEditDtoToSysConfig(sysConfigEditDto)));
    }

    /**
     * 删除参数配置
     */
    @PreAuthorize("@ss.hasPermi('system:config:remove')")
    @Log(title = "参数管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysConfigRemoveDto request) {
        configService.deleteConfigByIds(request.getConfigIds());
        return R.ok();
    }

    /**
     * 刷新参数缓存
     */
    @PreAuthorize("@ss.hasPermi('system:config:remove')")
    @Log(title = "参数管理", businessType = BusinessType.CLEAN)
    @PostMapping("/refreshCache")
    public R<Void> refreshCache(@RequestBody SysConfigRefreshCacheDto request) {
        configService.resetConfigCache();
        return R.ok();
    }
}
