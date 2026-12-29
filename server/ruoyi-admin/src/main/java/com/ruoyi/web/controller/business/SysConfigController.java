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
 * 参数设置
 * 管理系统参数及按键名读取的缓存。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/config")
public class SysConfigController {
    @Autowired
    private ISysConfigService configService;

    /**
     * 分页查询系统参数
     * 按名称、键名、是否内置和创建时间等条件筛选。需要 system:config:list 权限。
     *
     * @param sysConfigListDto 系统参数筛选条件和分页参数
     * @return 系统参数列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:config:list')")
    @PostMapping("/list")
    public PageRes<SysConfigListVo> list(@Valid @RequestBody SysConfigListDto sysConfigListDto) {
        SysConfigQueryPojo config = SysConfigConverter.sysConfigListDtoToSysConfigQueryPojo(sysConfigListDto);
        return PageRes.from(configService.selectConfigList(config, sysConfigListDto.toPage()), SysConfigConverter::sysConfigToSysConfigListVo);
    }

    /**
     * 导出系统参数
     * 沿用参数列表的筛选条件，导出全部匹配记录。需要 system:config:export 权限。
     *
     * @param response 输出系统参数 Excel 文件
     * @param sysConfigExportDto 系统参数筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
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
     * 获取系统参数详情
     * 使用参数编号读取完整配置，按键名取值请调用 configKey 接口。需要 system:config:query 权限。
     *
     * @param request 系统参数编号
     * @return 参数配置及版本号
     */
    @PreAuthorize("@ss.hasPermi('system:config:query')")
    @PostMapping("/detail")
    public R<SysConfigDetailVo> getInfo(@Valid @RequestBody SysConfigDetailDto request) {
        return R.detail(SysConfigConverter.sysConfigToSysConfigDetailVo(configService.selectConfigById(request.getConfigId())));
    }

    /**
     * 按键名读取参数值
     * 优先读取缓存，未命中时查询系统配置。需要登录。
     *
     * @param request 参数键名
     * @return 记录不存在时返回空字符串，记录存在时原样返回参数值，允许为 null
     * @Nullable data
     */
    @PostMapping("/configKey")
    public R<String> getConfigKey(@Valid @RequestBody SysConfigKeyDto request) {
        return R.ok(configService.selectConfigByKey(request.getConfigKey()));
    }

    /**
     * 新增系统参数
     * 参数键名须唯一，保存后可按键名取值。需要 system:config:add 权限。
     *
     * @param sysConfigCreateDto 参数名称、键名、键值及内置标记
     * @return 参数创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:config:add')")
    @Log(title = "参数管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysConfigCreateDto sysConfigCreateDto) {
        return R.changed(configService.insertConfig(SysConfigConverter.sysConfigCreateDtoToSysConfig(sysConfigCreateDto)));
    }

    /**
     * 修改系统参数
     * 按版本更新配置，改名后使用新键名读取。需要 system:config:edit 权限。
     *
     * @param sysConfigEditDto 参数编号、版本号及配置内容
     * @return 参数修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:config:edit')")
    @Log(title = "参数管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysConfigEditDto sysConfigEditDto) {
        return R.changed(configService.updateConfig(SysConfigConverter.sysConfigEditDtoToSysConfig(sysConfigEditDto)));
    }

    /**
     * 删除系统参数
     * 只允许删除非内置参数，支持一次指定多个编号。需要 system:config:remove 权限。
     *
     * @param request 待删除的参数编号列表
     * @return 参数删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:config:remove')")
    @Log(title = "参数管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysConfigRemoveDto request) {
        configService.deleteConfigByIds(request.getConfigIds());
        return R.ok();
    }

    /**
     * 刷新系统参数缓存
     * 清除已有参数缓存并从数据库重新加载。需要 system:config:remove 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 参数缓存刷新结果
     */
    @PreAuthorize("@ss.hasPermi('system:config:remove')")
    @Log(title = "参数管理", businessType = BusinessType.CLEAN)
    @PostMapping("/refreshCache")
    public R<Void> refreshCache(@RequestBody SysConfigRefreshCacheDto request) {
        configService.resetConfigCache();
        return R.ok();
    }
}
