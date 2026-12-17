package com.ruoyi.web.controller.monitor;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.system.service.ISysUserOnlineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 在线用户监控
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController extends BaseController {
    @Autowired
    private ISysUserOnlineService userOnlineService;

    @Autowired
    private RedisCache redisCache;

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @GetMapping("/list")
    public TableDataInfo<SysUserOnline> list(SysUserOnline onlineDto) {
        Date begin = MapUtil.getDate(onlineDto.getParams(), "beginLoginTime");
        Date end = MapUtil.getDate(onlineDto.getParams(), "endLoginTime");
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        List<SysUserOnline> userOnlineList = new ArrayList<>();
        for (String key : keys) {
            LoginUser user = redisCache.getCacheObject(key);
            SysUserOnline session = userOnlineService.loginUserToUserOnline(user);
            if (session == null || !matchesSession(session, onlineDto)) {
                continue;
            }
            Long loginTime = session.getLoginTime();
            if (begin != null && (loginTime == null || loginTime < begin.getTime())) {
                continue;
            }
            if (end != null && (loginTime == null || loginTime >= end.getTime() + 1000L)) {
                continue;
            }
            userOnlineList.add(session);
        }
        Collections.reverse(userOnlineList);
        return getDataTable(userOnlineList);
    }

    private boolean matchesSession(SysUserOnline session, SysUserOnline filter) {
        return contains(session.getTokenId(), filter.getTokenId())
                && contains(session.getUserName(), filter.getUserName())
                && contains(session.getDeptName(), filter.getDeptName())
                && contains(session.getIpaddr(), filter.getIpaddr())
                && contains(session.getLoginLocation(), filter.getLoginLocation())
                && contains(session.getOs(), filter.getOs())
                && contains(session.getBrowser(), filter.getBrowser());
    }

    private boolean contains(String value, String keyword) {
        return StrUtil.isBlank(keyword) || StrUtil.containsIgnoreCase(value, keyword);
    }

    /**
     * 强退用户
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @DeleteMapping("/{tokenId}")
    public AjaxResult forceLogout(@PathVariable String tokenId) {
        redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
        return success();
    }
}
