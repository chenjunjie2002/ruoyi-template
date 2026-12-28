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
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;
import static com.ruoyi.common.constant.ChangeLogConstants.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 校验变更日志的可见范围，筛选允许查看的字段并处理敏感值。 */
@UtilityClass
public class SysChangeLogServiceImplFacility {

    /**
     * 检查查看变更记录所需的授权。
     *
     * @param allowed 是否允许当前账号查看
     * @throws ServiceException 当前账号无权查看
     */
    public void requireAccess(boolean allowed) {
        if (!allowed) {
            throw new ServiceException("没有权限访问该记录", HttpStatus.FORBIDDEN);
        }
    }

    /**
     * 校验变更查询的对象类型和来源。指定对象编号时必须同时指定对象类型。
     *
     * @param query 客户端提交的筛选条件
     * @param allowed 当前账号可查询的对象类型标识
     * @throws ServiceException 对象类型缺失、来源无效或没有查看权限
     */
    public void checkQuery(SysChangeLogQueryDto query, Set<String> allowed) {
        String type = query.getObjectType();
        String source = query.getSourceKey();
        if (query.getObjectId() != null && !OBJECTS.containsKey(StrUtil.nullToEmpty(type))) {
            throw new ServiceException("请选择对象类型");
        }
        requireAccess(!allowed.isEmpty() && (StrUtil.isEmpty(type) || allowed.contains(type))
                && (StrUtil.isEmpty(source) || SOURCES.containsKey(source) && allowed.contains(source)));
    }

    /**
     * 从变更快照中提取已登记字段，对普通账号隐藏非空敏感值。
     *
     * @param objectType 变更对象类型，用于选择字段显示名称
     * @param payload 包含变更前后值的 JSON 明细
     * @param admin 是否为内置管理员
     * @return 可查看的字段名称、前后值和脱敏标记
     */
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
                String label = ChangeObjectType.DEPT.getValue().equals(objectType) && SysDept.Fields.email.equals(key) ? DEPT_EMAIL_LABEL : FIELDS.get(key);
                fields.add(new SysChangeLogVo.FieldChange(key, label,
                        masked && StrUtil.isNotEmpty(before) ? MASK : before,
                        masked && StrUtil.isNotEmpty(after) ? MASK : after, masked));
            }
        }
        return fields;
    }

    /**
     * 按查询权限筛选可查看变更记录的业务对象。
     *
     * @param viewer 已核对权限的当前用户
     * @return 对象标识与显示名称的映射
     */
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

    /**
     * 按映射迭代顺序组装变更日志筛选项。
     *
     * @param labels 选项编码与显示名称的映射
     * @return 前端可选的值和标签列表
     */
    public List<SysChangeOptionsVo.Option> options(Map<String, String> labels) {
        return labels.entrySet().stream()
                .map((Map.Entry<String, String> entry) -> new SysChangeOptionsVo.Option(entry.getKey(), entry.getValue())).toList();
    }
}
