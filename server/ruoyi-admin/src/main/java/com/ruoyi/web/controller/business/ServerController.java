package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.ServerDetailDto;
import com.ruoyi.common.core.domain.vo.ServerInfoVo;
import com.ruoyi.framework.web.domain.Server;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 服务器监控
 * 读取运行后端服务的主机和 JVM 资源指标。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/server")
public class ServerController {
    /**
     * 获取服务器运行状态
     * 采集处理器、物理内存、JVM、主机及文件系统的当前指标。需要 monitor:server:list 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 服务器资源使用快照
     */
    @PreAuthorize("@ss.hasPermi('monitor:server:list')")
    @PostMapping
    public R<ServerInfoVo> getInfo(@RequestBody ServerDetailDto request) {
        return R.ok(new Server().snapshot());
    }
}
