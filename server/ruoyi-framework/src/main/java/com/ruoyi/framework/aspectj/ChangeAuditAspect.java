package com.ruoyi.framework.aspectj;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.core.domain.entity.SysChangeLog;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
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
import org.springframework.transaction.TransactionStatus;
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
    /** 查询变更前后业务记录的映射器。 */
    private final SysChangeLogMapper mapper;
    /** 写入业务变更明细的服务。 */
    private final ISysChangeLogService service;
    /** 控制审计与业务写入事务范围的事务管理器。 */
    private final PlatformTransactionManager transactionManager;

    /**
     * 在业务事务内比对变更前后的实际数据，按字段和关联差异生成审计记录。
     *
     * @param point 被审计的业务调用
     * @param audit 声明来源、动作、对象和关联的审计规则
     * @return 业务方法的原始返回值
     * @throws Throwable 执行业务方法或保存审计记录失败时
     */
    @Around("@annotation(audit)")
    public Object record(ProceedingJoinPoint point, ChangeAudit audit) throws Throwable {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new ServiceException("变更审计需要业务事务");
        }
        Object[] args = point.getArgs();
        ChangeObjectType type = audit.objectType();
        boolean creating = audit.action() == ChangeAction.CREATE
                || (audit.insertArgument() >= 0 && Boolean.TRUE.equals(args[audit.insertArgument()]));
        String eventId = audit.batchArgument() < 0 ? IdUtil.getSnowflakeNextIdStr() : (String) args[audit.batchArgument()];
        Set<String> ids = creating ? Set.of() : objectIds(args, audit);
        if (type == ChangeObjectType.DEPT && audit.action() == ChangeAction.UPDATE) {
            SysDept dept = (SysDept) args[audit.idArgument()];
            ids = new TreeSet<String>(mapper.selectAffectedDeptIds(dept.getId(), dept.getSysDeptId()));
        }
        Map<String, Map<String, Object>> before = snapshot(type, ids, audit.relations());
        if ((audit.action() == ChangeAction.GRANT || audit.action() == ChangeAction.REVOKE) && before.size() != ids.size()) {
            throw new ServiceException("授权用户不存在");
        }

        // 修改字典类型时，关联的字典数据按原主键单独留痕，并沿用同一操作编号。
        Set<String> codes = Set.of();
        if (type == ChangeObjectType.DICT && audit.action() == ChangeAction.UPDATE && !before.isEmpty()) {
            SysDictType dict = (SysDictType) args[audit.idArgument()];
            String oldType = MapUtil.getStr(before.get(dict.getId()), SysDictType.Fields.dictType);
            if (!Objects.equals(oldType, dict.getDictType())) {
                codes = new TreeSet<String>(mapper.selectDictCodes(oldType));
            }
        }
        Map<String, Map<String, Object>> oldData = snapshot(ChangeObjectType.DATA, codes, audit.relations());
        Object result = point.proceed();
        if (creating) {
            ids = objectIds(args, audit);
        }
        Map<String, Map<String, Object>> after = snapshot(type, ids, audit.relations());
        if (creating && after.isEmpty()) {
            throw new ServiceException("无法读取新增记录");
        }
        List<SysChangeLog> rows = new ArrayList<SysChangeLog>();
        if (!codes.isEmpty()) {
            Map<String, Map<String, Object>> newData = snapshot(ChangeObjectType.DATA, codes, audit.relations());
            for (String code : codes) {
                String key = SysDictData.Fields.dictType;
                String oldType = MapUtil.getStr(oldData.get(code), key);
                String newType = MapUtil.getStr(newData.get(code), key);
                if (!Objects.equals(oldType, newType)) {
                    rows.add(entry(audit, eventId, ChangeObjectType.DATA, newData.get(code), Map.of(key, new String[]{oldType, newType})));
                }
            }
        }
        boolean profile = audit.profile();
        for (String id : ids) {
            Map<String, Object> oldRow = before.getOrDefault(id, Map.of());
            Map<String, Object> newRow = after.getOrDefault(id, Map.of());
            if (oldRow.isEmpty() && newRow.isEmpty()) {
                continue;
            }
            Map<String, Object> record = newRow.isEmpty() ? oldRow : newRow;
            Map<String, String[]> changes = new LinkedHashMap<String, String[]>();
            Set<String> keys = new LinkedHashSet<String>(oldRow.keySet());
            keys.addAll(newRow.keySet());
            for (String key : keys) {
                if (!FIELDS.containsKey(key) || (type == ChangeObjectType.USER && SysDept.Fields.deptName.equals(key))
                        || oldRow.get(key) instanceof Map || newRow.get(key) instanceof Map) {
                    continue;
                }
                if (!Objects.equals(oldRow.get(key), newRow.get(key))) {
                    if (type == ChangeObjectType.CONFIG && SysConfig.Fields.configValue.equals(key)
                            && (protectedConfig(oldRow) || protectedConfig(newRow))) {
                        changes.put(key, new String[]{oldRow.isEmpty() ? null : MASK, newRow.isEmpty() ? null : MASK});
                    } else {
                        changes.put(key, new String[]{value(type, oldRow, key), value(type, newRow, key)});
                    }
                }
            }
            for (String relation : audit.relations()) {
                Map<String, String> removed = difference(oldRow, newRow, relation);
                Map<String, String> added = difference(newRow, oldRow, relation);
                if (added.isEmpty() && removed.isEmpty()) {
                    continue;
                }
                profile = false;
                if (SysUser.Fields.roleIds.equals(relation)) {
                    // 拆开每项角色关系，查询角色历史时不带出同次保存的其他角色和用户资料。
                    removed.forEach((String roleId, String name) -> rows.add(entry(audit, eventId, type, record,
                            Map.of(relation, new String[]{name, null})).setSysRoleId(roleId)));
                    added.forEach((String roleId, String name) -> rows.add(entry(audit, eventId, type, record,
                            Map.of(relation, new String[]{null, name})).setSysRoleId(roleId)));
                } else {
                    changes.put(relation, new String[]{names(removed), names(added)});
                }
            }
            profile &= PROFILE_FIELDS.containsAll(changes.keySet());
            boolean password = audit.action() == ChangeAction.RESET_PASSWORD
                    && result instanceof Integer count && count > 0;
            if (!changes.isEmpty() || password) {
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

    /**
     * 检查参数名称或键名是否命中密码规则。
     *
     * @param snapshot 系统参数快照
     * @return 参数值需要保护时为 true
     */
    private boolean protectedConfig(Map<String, Object> snapshot) {
        return ReUtil.contains(PASSWORD_KEY_PATTERN, MapUtil.getStr(snapshot, SysConfig.Fields.configKey))
                || ReUtil.contains(PASSWORD_KEY_PATTERN, MapUtil.getStr(snapshot, SysConfig.Fields.configName));
    }

    /**
     * 按审计注解定位参数中的单个主键或主键数组。
     *
     * @param args 业务方法的实际参数
     * @param audit 主键位置及字段规则
     * @return 去重后的对象编号集合
     */
    private Set<String> objectIds(Object[] args, ChangeAudit audit) {
        Object value = args[audit.idArgument()];
        if (StrUtil.isNotBlank(audit.idField())) {
            value = BeanUtil.getProperty(value, audit.idField());
        }
        if (value instanceof String[] ids) {
            return Arrays.stream(ids).filter(Objects::nonNull).collect(Collectors.toCollection(TreeSet<String>::new));
        }
        if (value instanceof String id) {
            return Set.of(id);
        }
        throw new ServiceException("缺少变更记录编号");
    }

    /**
     * 按编号批量读取主记录，并补齐指定关联的编号和名称。
     *
     * @param type 变更对象类型
     * @param ids 待采集的对象编号
     * @param relations 需要采集的关联字段
     * @return 按对象编号索引的字段快照
     */
    private Map<String, Map<String, Object>> snapshot(ChangeObjectType type, Set<String> ids, String[] relations) {
        Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
        if (ids.isEmpty()) {
            return rows;
        }
        for (Map<String, Object> item : mapper.selectAuditObjects(type.getValue(), ids)) {
            rows.put(MapUtil.getStr(item, SysChangeLog.Fields.objectId), item);
        }
        if (rows.isEmpty()) {
            return rows;
        }
        for (String relation : relations) {
            Map<String, Map<String, String>> links = new HashMap<String, Map<String, String>>();
            for (Map<String, Object> link : mapper.selectAuditLinks(relation, rows.keySet())) {
                String ownerId = MapUtil.getStr(link, SysUser.Fields.id);
                String linkedId = MapUtil.getStr(link, SysChangeLog.Fields.objectId);
                links.computeIfAbsent(ownerId, (String key) -> new LinkedHashMap<String, String>())
                        .put(linkedId, display(linkedId, MapUtil.getStr(link, SysChangeLog.Fields.objectName)));
            }
            links.forEach((String id, Map<String, String> names) -> rows.get(id).put(relation, names));
        }
        return rows;
    }

    /**
     * 找出只在左侧快照里存在的关联。
     *
     * @param left 基准快照
     * @param right 待排除的关联快照
     * @param relation 关联字段名
     * @return 差异项的编号和显示名称
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> difference(Map<String, Object> left, Map<String, Object> right, String relation) {
        Map<String, String> delta = new LinkedHashMap<String, String>((Map<String, String>) left.getOrDefault(relation, Map.of()));
        delta.keySet().removeAll(((Map<?, ?>) right.getOrDefault(relation, Map.of())).keySet());
        return delta;
    }

    /**
     * 按采集顺序拼接关联项显示名称。
     *
     * @param links 关联编号和显示名称
     * @return 用顿号连接的名称，无关联时为 null
     */
    private String names(Map<String, String> links) {
        return links.isEmpty() ? null : String.join("、", links.values());
    }

    /**
     * 保留业务原值并附加当时的显示名称。
     *
     * @param id 编号或原始值
     * @param name 业务名称或字典标签
     * @return 编号与名称的组合，缺少名称时仅返回原值
     */
    private String display(Object id, String name) {
        return StrUtil.isBlank(name) ? Convert.toStr(id) : id + " · " + name;
    }

    /**
     * 把快照字段转换成审计展示文本，保留部门编号及字典原值。
     *
     * @param type 变更对象类型
     * @param row 记录的字段快照
     * @param key 目标字段名
     * @return 变更时的字段值和可用的中文说明
     */
    private String value(ChangeObjectType type, Map<String, Object> row, String key) {
        if (SysUser.Fields.sysDeptId.equals(key) && row.get(key) != null) {
            return display(row.get(key), MapUtil.getStr(row, SysDept.Fields.deptName));
        }
        String value = MapUtil.getStr(row, key);
        if (value != null && type == ChangeObjectType.NOTICE && SysNotice.Fields.status.equals(key)) {
            return display(value, NOTICE_STATUS.get(value));
        }
        if (value == null || !VALUE_LABELS.containsKey(key)) {
            return value;
        }
        return display(value, VALUE_LABELS.get(key).get(value));
    }

    /**
     * 将操作人、变更来源、对象和字段差异组装为一条审计记录。
     *
     * @param audit 审计注解
     * @param eventId 同一批次共享的操作编号
     * @param type 变更对象类型
     * @param record 对象快照
     * @param changes 各字段的原值和新值
     * @return 待保存的变更日志
     */
    private SysChangeLog entry(ChangeAudit audit, String eventId, ChangeObjectType type, Map<String, Object> record,
                               Map<String, String[]> changes) {
        return new SysChangeLog().setEventId(eventId)
                .setSysUserId(SecurityUtils.getUserId()).setActorName(SecurityUtils.getUsername())
                .setSourceKey(audit.source().getValue()).setActionKey(audit.action().getValue()).setObjectType(type.getValue())
                .setObjectId(MapUtil.getStr(record, SysChangeLog.Fields.objectId))
                .setObjectName(StrUtil.subPre(StrUtil.nullToEmpty(MapUtil.getStr(record, SysChangeLog.Fields.objectName)), 128))
                .setSysDeptId(type == ChangeObjectType.DEPT ? MapUtil.getStr(record, SysChangeLog.Fields.objectId)
                        : MapUtil.getStr(record, SysUser.Fields.sysDeptId))
                .setChanges(JSON.toJSONString(changes));
    }

    /**
     * 批量保存审计记录，写入失败时抛出业务异常。
     *
     * @param rows 本次非空变更记录列表
     */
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

    /**
     * 注册提交回调，处理普通资料的独立审计，并将操作编号关联到请求。
     *
     * @param rows 本次变更记录
     * @param profile 是否在业务提交后另开事务保存审计
     */
    private void afterCommit(List<SysChangeLog> rows, boolean profile) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            /** 业务提交后按需独立保存审计，成功后向当前请求写入操作编号。 */
            @Override
            public void afterCommit() {
                SysChangeLog first = rows.get(0);
                try {
                    if (profile) {
                        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
                        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                        transaction.executeWithoutResult((TransactionStatus status) -> write(rows));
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
