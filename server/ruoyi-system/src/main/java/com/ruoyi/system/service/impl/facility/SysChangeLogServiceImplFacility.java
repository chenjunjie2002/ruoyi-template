package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import java.util.Map;
import java.util.LinkedHashMap;
import com.ruoyi.common.core.domain.model.LoginUser;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;
import static com.ruoyi.common.constant.ChangeLogConstants.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@UtilityClass
public class SysChangeLogServiceImplFacility {

    public void requireAccess(boolean allowed) {
        if (!allowed) {
            throw new ServiceException("没有权限访问该记录", HttpStatus.FORBIDDEN);
        }
    }

    public void checkQuery(SysChangeLogQueryDto query, Set<String> allowed) {
        String type = query.getObjectType();
        String source = query.getSourceKey();
        if (query.getObjectId() != null && !OBJECTS.containsKey(StrUtil.nullToEmpty(type))) {
            throw new ServiceException("请选择对象类型");
        }
        requireAccess(!allowed.isEmpty() && (StrUtil.isEmpty(type) || allowed.contains(type))
                && (StrUtil.isEmpty(source) || SOURCES.containsKey(source) && allowed.contains(source)));
    }

    public List<SysChangeLogVo.FieldChange> visibleFields(String objectType, String payload, boolean admin) {
        List<SysChangeLogVo.FieldChange> fields = new ArrayList<SysChangeLogVo.FieldChange>();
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

    public Map<String, String> visibleObjects(LoginUser viewer) {
        if (viewer.getUser().isAdmin()) {
            return OBJECTS;
        }
        Map<String, String> allowed = new LinkedHashMap<String, String>();
        QUERY_PERMISSIONS.forEach((String type, String permission) -> {
            if (viewer.getPermissions().contains(permission)) {
                allowed.put(type, OBJECTS.get(type));
            }
        });
        return allowed;
    }

    public List<SysChangeOptionsVo.Option> options(Map<String, String> labels) {
        return labels.entrySet().stream()
                .map((Map.Entry<String, String> entry) -> new SysChangeOptionsVo.Option(entry.getKey(), entry.getValue())).toList();
    }
}
