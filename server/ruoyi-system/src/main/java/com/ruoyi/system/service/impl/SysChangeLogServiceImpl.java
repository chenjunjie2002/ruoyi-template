package com.ruoyi.system.service.impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysChangeLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
        if (user == null) {
            throw new ServiceException("没有权限访问该记录", HttpStatus.FORBIDDEN);
        }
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
            for (Map<String, Object> row : baseMapper.selectViewerPermissions(grants.keySet())) {
                Set<String> rolePermissions = grants.get(MapUtil.getStr(row, SysRole.Fields.roleId));
                for (String permission : StrUtil.splitTrim(MapUtil.getStr(row, SysMenu.Fields.perms), ',')) {
                    if (QUERY_PERMISSIONS.containsValue(permission) || DELETED_DETAIL.equals(permission)) {
                        rolePermissions.add(permission);
                        permissions.add(permission);
                    }
                }
            }
        }
        if (permissions.stream().noneMatch(QUERY_PERMISSIONS::containsValue)) {
            throw new ServiceException("没有权限访问该记录", HttpStatus.FORBIDDEN);
        }
        user.setRoles(roles);
        return new LoginUser(user, permissions);
    }

    @Override
    public Map<String, String> visibleObjects(LoginUser viewer) {
        if (viewer.getUser().isAdmin()) {
            return OBJECTS;
        }
        Map<String, String> allowed = new LinkedHashMap<>();
        QUERY_PERMISSIONS.forEach((type, permission) -> {
            if (viewer.getPermissions().contains(permission)) {
                allowed.put(type, OBJECTS.get(type));
            }
        });
        return allowed;
    }

    @Override
    public List<SysChangeLogVo> selectChanges(SysChangeLogQueryDto changeLogQueryDto, LoginUser viewer,
                                              String userScope, String roleScope, String deptScope) {
        boolean admin = viewer.getUser().isAdmin();
        String type = changeLogQueryDto.getObjectType();
        String source = changeLogQueryDto.getSourceKey();
        if (changeLogQueryDto.getObjectId() != null && !OBJECTS.containsKey(StrUtil.nullToEmpty(type))) {
            throw new ServiceException("请选择对象类型");
        }
        Set<String> allowed = visibleObjects(viewer).keySet();
        if (allowed.isEmpty() || (StrUtil.isNotEmpty(type) && !allowed.contains(type))
                || (StrUtil.isNotEmpty(source) && (!SOURCES.containsKey(source) || !allowed.contains(source)))) {
            throw new ServiceException("没有权限访问该记录", HttpStatus.FORBIDDEN);
        }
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
                row.setFields(visibleFields(row.getObjectType(), row.getPayload(), admin));
                row.setPayload(null);
            }
        }
        return rows;
    }

    private List<SysChangeLogVo.FieldChange> visibleFields(String objectType, String payload, boolean admin) {
        List<SysChangeLogVo.FieldChange> fields = new ArrayList<>();
        for (String json : JSON.parseArray(payload, String.class)) {
            JSONObject changes = JSON.parseObject(json);
            for (String key : changes.keySet()) {
                // 只回显已登记的业务字段，所有账号均不读取密码。
                if (!FIELDS.containsKey(key)) {
                    continue;
                }
                JSONArray pair = changes.getJSONArray(key);
                boolean masked = !admin && SENSITIVE_FIELDS.contains(key);
                String before = pair.getString(0);
                String after = pair.getString(1);
                String label = DEPT.equals(objectType) && SysDept.Fields.email.equals(key) ? DEPT_EMAIL_LABEL : FIELDS.get(key);
                fields.add(new SysChangeLogVo.FieldChange(key, label,
                        masked && StrUtil.isNotEmpty(before) ? MASK : before,
                        masked && StrUtil.isNotEmpty(after) ? MASK : after, masked));
            }
        }
        return fields;
    }
}
