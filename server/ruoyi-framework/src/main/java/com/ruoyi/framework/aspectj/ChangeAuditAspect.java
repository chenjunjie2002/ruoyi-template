package com.ruoyi.framework.aspectj;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.SysChangeLog;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.service.ISysChangeLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.*;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/** 同一事务中锁定业务记录、比对提交结果。禁止序列化整个请求或用户实体。 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
@Log4j2
public class ChangeAuditAspect {
    private final SysChangeLogMapper mapper;
    private final ISysChangeLogService service;
    private final PlatformTransactionManager transactionManager;

    @Around("@annotation(audit)")
    public Object record(ProceedingJoinPoint point, ChangeAudit audit) throws Throwable {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new ServiceException("变更审计需要业务事务");
        }
        Object[] args = point.getArgs();
        String type = StrUtil.blankToDefault(audit.objectType(), audit.source());
        if (!OBJECTS.containsKey(type) || !SOURCES.containsKey(audit.source()) || !ACTIONS.containsKey(audit.action())) {
            throw new ServiceException("未登记的变更审计类型");
        }
        boolean creating = CREATE.equals(audit.action())
                || (audit.insertArgument() >= 0 && Boolean.TRUE.equals(args[audit.insertArgument()]));
        String eventId = audit.batchArgument() < 0 ? IdUtil.getSnowflakeNextIdStr() : (String) args[audit.batchArgument()];
        Set<Long> ids = creating ? Set.of() : objectIds(args, audit);
        Map<Long, Map<String, Object>> before = snapshot(type, ids, audit.relations());
        if ((GRANT.equals(audit.action()) || REVOKE.equals(audit.action())) && before.size() != ids.size()) {
            throw new ServiceException("授权用户不存在");
        }
        Object result = point.proceed();
        if (creating) {
            ids = objectIds(args, audit);
        }
        Map<Long, Map<String, Object>> after = snapshot(type, ids, audit.relations());
        if (creating && after.isEmpty()) {
            throw new ServiceException("无法读取新增记录");
        }
        List<SysChangeLog> rows = new ArrayList<>();
        boolean profile = audit.profile();
        for (Long id : ids) {
            Map<String, Object> oldRow = before.getOrDefault(id, Map.of());
            Map<String, Object> newRow = after.getOrDefault(id, Map.of());
            if (oldRow.isEmpty() && newRow.isEmpty()) {
                continue;
            }
            Map<String, Object> record = newRow.isEmpty() ? oldRow : newRow;
            Map<String, String[]> changes = new LinkedHashMap<>();
            Set<String> keys = new LinkedHashSet<>(oldRow.keySet());
            keys.addAll(newRow.keySet());
            for (String key : keys) {
                if (!FIELDS.containsKey(key) || oldRow.get(key) instanceof Map || newRow.get(key) instanceof Map) {
                    continue;
                }
                if (!Objects.equals(oldRow.get(key), newRow.get(key))) {
                    changes.put(key, new String[]{value(oldRow, key), value(newRow, key)});
                }
            }
            for (String relation : audit.relations()) {
                Map<Long, String> removed = difference(oldRow, newRow, relation);
                Map<Long, String> added = difference(newRow, oldRow, relation);
                if (added.isEmpty() && removed.isEmpty()) {
                    continue;
                }
                profile = false;
                if (SysUser.Fields.roleIds.equals(relation)) {
                    // 拆开每项角色关系，查询角色历史时不带出同次保存的其他角色和用户资料。
                    removed.forEach((roleId, name) -> rows.add(entry(audit, eventId, type, record,
                            Map.of(relation, new String[]{name, null})).setLinkedRoleId(roleId)));
                    added.forEach((roleId, name) -> rows.add(entry(audit, eventId, type, record,
                            Map.of(relation, new String[]{null, name})).setLinkedRoleId(roleId)));
                } else {
                    changes.put(relation, new String[]{names(removed), names(added)});
                }
            }
            profile &= PROFILE_FIELDS.containsAll(changes.keySet());
            boolean reset = RESET_PASSWORD.equals(audit.action()) && result instanceof Integer count && count > 0;
            if (!changes.isEmpty() || reset) {
                rows.add(entry(audit, eventId, type, record, changes));
            }
        }
        if (!rows.isEmpty()) {
            if (!profile) {
                write(rows);
            }
            afterCommit(rows, profile);
        }
        return result;
    }

    private Set<Long> objectIds(Object[] args, ChangeAudit audit) {
        Object value = args[audit.idArgument()];
        if (StrUtil.isNotBlank(audit.idField())) {
            value = BeanUtil.getProperty(value, audit.idField());
        }
        if (value instanceof Long[] ids) {
            return Arrays.stream(ids).filter(Objects::nonNull).collect(Collectors.toCollection(TreeSet::new));
        }
        if (value instanceof Long id) {
            return Set.of(id);
        }
        throw new ServiceException("缺少变更记录编号");
    }

    private Map<Long, Map<String, Object>> snapshot(String type, Set<Long> ids, String[] relations) {
        Map<Long, Map<String, Object>> rows = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return rows;
        }
        for (Map<String, Object> item : mapper.selectAuditObjects(type, ids)) {
            rows.put(MapUtil.getLong(item, SysChangeLog.Fields.objectId), item);
        }
        if (rows.isEmpty()) {
            return rows;
        }
        String ownerField = USER.equals(type) ? SysUser.Fields.userId : SysRole.Fields.roleId;
        for (String relation : relations) {
            Map<Long, Map<Long, String>> links = new HashMap<>();
            for (Map<String, Object> link : mapper.selectAuditLinks(relation, rows.keySet())) {
                Long ownerId = MapUtil.getLong(link, ownerField);
                Long linkedId = MapUtil.getLong(link, SysChangeLog.Fields.objectId);
                links.computeIfAbsent(ownerId, key -> new LinkedHashMap<>())
                        .put(linkedId, display(linkedId, MapUtil.getStr(link, SysChangeLog.Fields.objectName)));
            }
            links.forEach((id, names) -> rows.get(id).put(relation, names));
        }
        return rows;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, String> difference(Map<String, Object> left, Map<String, Object> right, String relation) {
        Map<Long, String> delta = new LinkedHashMap<>((Map<Long, String>) left.getOrDefault(relation, Map.of()));
        delta.keySet().removeAll(((Map<?, ?>) right.getOrDefault(relation, Map.of())).keySet());
        return delta;
    }

    private String names(Map<Long, String> links) {
        return links.isEmpty() ? null : String.join("、", links.values());
    }

    private String display(Object id, String name) {
        return StrUtil.isBlank(name) ? Convert.toStr(id) : id + " · " + name;
    }

    private String value(Map<String, Object> row, String key) {
        if (SysUser.Fields.deptId.equals(key) && row.get(key) != null) {
            return display(row.get(key), MapUtil.getStr(row, SysDept.Fields.deptName));
        }
        String value = MapUtil.getStr(row, key);
        if (value == null || !VALUE_LABELS.containsKey(key)) {
            return value;
        }
        return display(value, VALUE_LABELS.get(key).get(value));
    }

    private SysChangeLog entry(ChangeAudit audit, String eventId, String type, Map<String, Object> record,
                               Map<String, String[]> changes) {
        return new SysChangeLog().setEventId(eventId)
                .setActorId(SecurityUtils.getUserId()).setActorName(SecurityUtils.getUsername())
                .setSourceKey(audit.source()).setActionKey(audit.action()).setObjectType(type)
                .setObjectId(MapUtil.getLong(record, SysChangeLog.Fields.objectId))
                .setObjectName(MapUtil.getStr(record, SysChangeLog.Fields.objectName))
                .setDeptId(MapUtil.getLong(record, SysUser.Fields.deptId)).setChanges(JSON.toJSONString(changes));
    }

    private void write(List<SysChangeLog> rows) {
        try {
            if (service.saveBatch(rows)) {
                return;
            }
        } catch (RuntimeException ex) {
            SysChangeLog first = rows.get(0);
            log.error("变更审计写入失败，操作编号 {}，功能 {}，记录 {}，异常类型 {}",
                    first.getEventId(), first.getSourceKey(), first.getObjectId(), ex.getClass().getSimpleName());
        }
        throw new ServiceException("变更日志保存失败");
    }

    private void afterCommit(List<SysChangeLog> rows, boolean profile) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                SysChangeLog first = rows.get(0);
                try {
                    if (profile) {
                        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
                        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                        transaction.executeWithoutResult(status -> write(rows));
                    }
                } catch (RuntimeException ex) {
                    log.warn("普通资料已提交，变更审计未保存，操作编号 {}，功能 {}，记录 {}，异常类型 {}",
                            first.getEventId(), first.getSourceKey(), first.getObjectId(), ex.getClass().getSimpleName());
                    return;
                }
                RequestAttributes request = RequestContextHolder.getRequestAttributes();
                if (request != null) {
                    request.setAttribute(EVENT_ATTRIBUTE, first.getEventId(), RequestAttributes.SCOPE_REQUEST);
                }
            }
        });
    }
}
