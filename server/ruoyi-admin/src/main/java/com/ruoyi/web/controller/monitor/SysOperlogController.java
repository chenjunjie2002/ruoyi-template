package com.ruoyi.web.controller.monitor;

import com.github.pagehelper.PageHelper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.page.PageDomain;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.page.TableSupport;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.aspectj.DataScopeAspect;
import com.ruoyi.system.domain.SysOperLog;
import com.ruoyi.system.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.system.domain.vo.SysChangeLogVo;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 操作日志记录
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/operlog")
public class SysOperlogController extends BaseController {
    @Autowired
    private ISysOperLogService operLogService;

    @Autowired
    private ISysChangeLogService changeLogService;

    @PreAuthorize("@ss.hasPermi('monitor:operlog:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysOperLog operLog) {
        startPage();
        List<SysOperLog> list = operLogService.selectOperLogList(operLog);
        return getDataTable(list);
    }

    @Log(title = "操作日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysOperLog operLog) {
        List<SysOperLog> list = operLogService.selectOperLogList(operLog);
        ExcelUtil<SysOperLog> util = new ExcelUtil<SysOperLog>(SysOperLog.class);
        util.exportExcel(response, list, "操作日志");
    }

    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @DeleteMapping("/{operIds}")
    public AjaxResult remove(@PathVariable Long[] operIds) {
        return toAjax(operLogService.deleteOperLogByIds(operIds));
    }

    @Log(title = "操作日志", businessType = BusinessType.CLEAN)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @DeleteMapping("/clean")
    public AjaxResult clean() {
        operLogService.cleanOperLog();
        return success();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/changes")
    public TableDataInfo<SysChangeLogVo> changes(@Validated SysChangeLogQueryDto changeLogQueryDto) {
        // 实时核验账号和权限后再启动分页，避免 PageHelper 分页的是权限查询。
        LoginUser viewer = changeLogService.currentViewer();
        String userScope = changeScope(viewer, USER_QUERY, "u", "u");
        String roleScope = changeScope(viewer, ROLE_QUERY, "", "r");
        PageDomain page = TableSupport.buildPageRequest();
        try {
            PageHelper.startPage(Math.max(1, page.getPageNum()), Math.min(100, Math.max(1, page.getPageSize())));
            return getDataTable(changeLogService.selectChanges(changeLogQueryDto, userScope, roleScope,
                    viewer.getPermissions().contains(DELETED_DETAIL)));
        } finally {
            clearPage();
        }
    }

    private String changeScope(LoginUser viewer, String permission, String userAlias, String deptAlias) {
        if (viewer.getUser().isAdmin()) {
            return "";
        }
        if (!viewer.getPermissions().contains(permission)) {
            return null;
        }
        return DataScopeAspect.dataScopeSql(viewer.getUser(), userAlias, deptAlias,
                SysUser.COL_USER_ID, SysUser.COL_DEPT_ID, permission);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/changes/options")
    public R<Map<String, Map<String, String>>> changeOptions() {
        LoginUser viewer = changeLogService.currentViewer();
        Map<String, String> objects = new LinkedHashMap<>();
        if (viewer.getUser().isAdmin() || viewer.getPermissions().contains(USER_QUERY)) {
            objects.put(USER, OBJECTS.get(USER));
        }
        if (viewer.getUser().isAdmin() || viewer.getPermissions().contains(ROLE_QUERY)) {
            objects.put(ROLE, OBJECTS.get(ROLE));
        }
        return R.ok(Map.of("sources", SOURCES, "actions", ACTIONS, "fields", FIELDS, "objects", objects));
    }
}
