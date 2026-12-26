-- 2026-12-17 变更审计独立于可清空的操作日志。一个操作号关联同次提交的多条记录及成员关系。
-- 原有用户、角色的主键沿用 BIGINT，审计主键和操作号使用字符型雪花 ID。密码及其散列不得写入差异。
CREATE TABLE IF NOT EXISTS sys_change_log
(
    change_id      VARCHAR(32)                                       NOT NULL COMMENT '变更编号',
    event_id       VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '操作编号',
    source_key     VARCHAR(32)                                       NOT NULL COMMENT '发起功能',
    action_key     VARCHAR(32)                                       NOT NULL COMMENT '变更动作',
    actor_id       BIGINT                                            NOT NULL COMMENT '操作人编号',
    actor_name     VARCHAR(64)                                       NOT NULL COMMENT '操作账号',
    object_type    VARCHAR(32)                                       NOT NULL COMMENT '对象类型',
    object_id      BIGINT                                            NOT NULL COMMENT '记录编号',
    object_name    VARCHAR(128)                                      NOT NULL COMMENT '操作时的记录名称',
    dept_id        BIGINT                                                     DEFAULT NULL COMMENT '变更时用户所属部门',
    linked_role_id BIGINT                                                     DEFAULT NULL COMMENT '授权关系涉及的角色编号',
    changes        LONGTEXT                                          NOT NULL COMMENT '字段差异，按字段标识保存变更前后的值',
    create_by      VARCHAR(64)                                       NOT NULL DEFAULT '' COMMENT '创建者',
    create_time    DATETIME(3)                                       NOT NULL COMMENT '创建时间',
    update_by      VARCHAR(64)                                       NOT NULL DEFAULT '' COMMENT '更新者',
    update_time    DATETIME(3)                                       NOT NULL COMMENT '更新时间',
    remark         VARCHAR(500)                                               DEFAULT NULL COMMENT '备注',
    del_flag       CHAR(1)                                           NOT NULL DEFAULT '0' COMMENT '是否删除（0否 1是）',
    PRIMARY KEY (change_id),
    KEY idx_change_event (event_id, change_id),
    KEY idx_change_source (source_key, create_time),
    KEY idx_change_actor (actor_id, create_time),
    KEY idx_change_record (object_type, object_id, create_time),
    KEY idx_change_role (linked_role_id, create_time),
    KEY idx_change_time (create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='变更日志审计';

-- 2026-12-17 原操作日志保存同一操作编号。原日志独立异步写入，清空时不影响字段历史。
-- 只在首次执行时为现有表增加列和索引，避免重跑时重复变更。
SET @change_event_ddl = IF(
        EXISTS(SELECT 1
               FROM information_schema.columns
               WHERE table_schema = DATABASE()
                 AND table_name = 'sys_oper_log'
                 AND column_name = 'change_event_id'),
        'SELECT 1',
        'ALTER TABLE sys_oper_log ADD COLUMN change_event_id VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT ''变更操作编号'',
         ADD INDEX idx_oper_change_event (change_event_id)'
                        );
PREPARE change_event_stmt FROM @change_event_ddl;
EXECUTE change_event_stmt;
DEALLOCATE PREPARE change_event_stmt;

-- 2026-12-17 日志管理下增加按人查询的入口。用户和角色的记录历史沿用原查询权限。
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, route_name, is_cache,
                      menu_type, perms, icon, create_by, create_time)
SELECT '变更日志',
       parent.menu_id,
       3,
       'changes',
       'monitor/operlog/changes',
       'ChangeLog',
       1,
       'C',
       'monitor:changelog:list',
       'list',
       'admin',
       NOW()
FROM sys_menu parent
WHERE parent.path = 'log'
  AND parent.menu_type = 'M'
  AND EXISTS (SELECT 1
              FROM sys_menu child
              WHERE child.parent_id = parent.menu_id AND child.component = 'monitor/operlog/index')
  AND NOT EXISTS (SELECT 1 FROM sys_menu existing WHERE existing.perms = 'monitor:changelog:list');

-- 2026-12-17 已删除记录的字段明细需单独授权。脚本不增加任何现有角色的权限。
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, menu_type, perms, icon, create_by, create_time)
SELECT '已删除记录明细',
       parent.menu_id,
       1,
       '#',
       'F',
       'monitor:changelog:deleted',
       '#',
       'admin',
       NOW()
FROM sys_menu parent
WHERE parent.perms = 'monitor:changelog:list'
  AND NOT EXISTS (SELECT 1 FROM sys_menu existing WHERE existing.perms = 'monitor:changelog:deleted');
