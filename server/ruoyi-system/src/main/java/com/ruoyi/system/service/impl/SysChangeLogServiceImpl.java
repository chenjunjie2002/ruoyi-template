package com.ruoyi.system.service.impl;

import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.SysViewerPermissionPojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.impl.facility.SysChangeLogServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

@Service
public class SysChangeLogServiceImpl extends ServiceImpl<SysChangeLogMapper, SysChangeLog> implements ISysChangeLogService {

    @Override
public int batchInsertOrUpdate(List<SysChangeLog> list) {
return baseMapper.batchInsertOrUpdate(list);
}
    @Override
public int deleteByPrimaryKeyIn(List<String> list) {
return baseMapper.deleteByPrimaryKeyIn(list);
}
    @Override
public int updateBatch(List<SysChangeLog> list) {
return baseMapper.updateBatch(list);
}
    @Override
public int batchInsertSelectiveUseDefaultForNull(List<SysChangeLog> list) {
return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
}
    @Override
public int insertOnDuplicateUpdate(SysChangeLog record) {
return baseMapper.insertOnDuplicateUpdate(record);
}
    @Override
public int insertOnDuplicateUpdateSelective(SysChangeLog record) {
return baseMapper.insertOnDuplicateUpdateSelective(record);
}
    @Override
public int insertOrUpdateWithBLOBs(SysChangeLog record) {
return baseMapper.insertOrUpdateWithBLOBs(record);
}

    @Autowired
    private SysUserMapper userMapper;

    @Override
    public LoginUser currentViewer() {
        if (SecurityUtils.isAdmin()) {
            return SecurityUtils.getLoginUser();
        }
        // 每次读日志都校验当前部门、在用角色和有效权限。只读取身份字段，不改变登录缓存。
        SysUser user = new LambdaQueryChainWrapper<>(userMapper)
                .select(SysUser::getUserId, SysUser::getDeptId)
                .eq(SysUser::getUserId, SecurityUtils.getUserId())
                .eq(SysUser::getStatus, UserConstants.NORMAL).one();
        SysChangeLogServiceImplFacility.requireAccess(user != null);
        List<SysRole> roles = baseMapper.selectViewerRoles(user.getUserId());
        Map<String, Set<String>> grants = new HashMap<>();
        for (SysRole role : roles) {
            role.setPermissions(new HashSet<>());
            if (!role.isAdmin()) {
                grants.put(role.getRoleId(), role.getPermissions());
            }
        }
        Set<String> permissions = new HashSet<>();
        if (!grants.isEmpty()) {
            for (SysViewerPermissionPojo row : baseMapper.selectViewerPermissions(grants.keySet(), UserConstants.NORMAL)) {
                Set<String> rolePermissions = grants.get(row.getRoleId());
                for (String permission : StrUtil.splitTrim(row.getPerms(), ',')) {
                    if (QUERY_PERMISSIONS.containsValue(permission) || DELETED_DETAIL.equals(permission)) {
                        rolePermissions.add(permission);
                        permissions.add(permission);
                    }
                }
            }
        }
        SysChangeLogServiceImplFacility.requireAccess(permissions.stream().anyMatch(QUERY_PERMISSIONS::containsValue));
        user.setRoles(roles);
        return new LoginUser(user, permissions);
    }

    @Override
    public SysChangeOptionsVo changeOptions() {
        Map<String, String> objects = SysChangeLogServiceImplFacility.visibleObjects(currentViewer());
        return new SysChangeOptionsVo()
                .setSources(SOURCES.entrySet().stream().filter(entry -> objects.containsKey(entry.getKey()))
                        .map(entry -> new SysChangeOptionsVo.Option(entry.getKey(), entry.getValue())).toList())
                .setActions(SysChangeLogServiceImplFacility.options(ACTIONS))
                .setFields(SysChangeLogServiceImplFacility.options(FIELDS))
                .setObjects(SysChangeLogServiceImplFacility.options(objects));
    }

    @Override
    public List<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                              String userScope, String roleScope, String deptScope) {
        boolean admin = viewer.getUser().isAdmin();
        Set<String> allowed = SysChangeLogServiceImplFacility.visibleObjects(viewer).keySet();
        SysChangeLogServiceImplFacility.checkQuery(changeLogQueryDto, allowed);
        List<String> menuRoles = !admin && allowed.contains(MENU)
                ? viewer.getUser().getRoles().stream().filter(role -> !role.isAdmin()).map(SysRole::getRoleId).toList()
                : null;
        List<SysChangeLogVo> rows = baseMapper.selectChanges(changeLogQueryDto, allowed, menuRoles, deptScope,
                userScope, roleScope, admin || viewer.getPermissions().contains(DELETED_DETAIL));
        for (SysChangeLogVo row : rows) {
            if (row.getSourceKey() != null) {
                row.setSourceName(SOURCES.get(row.getSourceKey()));
            }
            row.setActionName(ACTIONS.get(row.getActionKey()));
            if (row.getPayload() != null) {
                row.setFields(SysChangeLogServiceImplFacility.visibleFields(row.getObjectType(), row.getPayload(), admin));
                row.setPayload(null);
            }
        }
        return rows;
    }
}
