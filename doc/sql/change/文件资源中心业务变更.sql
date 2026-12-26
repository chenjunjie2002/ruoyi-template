-- 本文件分两个阶段执行。首次建库先执行 2026-12-17 段。系统编号已迁移为字符串的库只执行末尾 2026-12-24 段。
-- 2026-12-17 资源中心按存储桶和对象键识别文件，重命名只改展示名。上传队列仅存放在浏览器。
CREATE TABLE IF NOT EXISTS sys_file_resource
(
    file_id     VARCHAR(32)                                       NOT NULL COMMENT '文件编号',
    bucket_name VARCHAR(63) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '存储桶',
    object_key  VARCHAR(512) COLLATE utf8mb4_bin                  NOT NULL COMMENT '对象键',
    file_name   VARCHAR(255)                                      NOT NULL COMMENT '文件名称',
    extension   VARCHAR(16)                                       NOT NULL COMMENT '文件格式',
    file_size   BIGINT                                                     DEFAULT NULL COMMENT '文件大小（字节）',
    owner_id    BIGINT                                            NOT NULL COMMENT '上传人编号',
    source_key  VARCHAR(24)                                       NOT NULL COMMENT '来源功能',
    upload_time DATETIME(3)                                                DEFAULT NULL COMMENT '上传时间',
    trash_time  DATETIME(3)                                                DEFAULT NULL COMMENT '移入回收站时间',
    version     INT                                               NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_by   VARCHAR(64)                                       NOT NULL DEFAULT '' COMMENT '创建者',
    create_time DATETIME(3)                                       NOT NULL COMMENT '创建时间',
    update_by   VARCHAR(64)                                       NOT NULL DEFAULT '' COMMENT '更新者',
    update_time DATETIME(3)                                       NOT NULL COMMENT '更新时间',
    del_flag    CHAR(1)                                           NOT NULL DEFAULT '0' COMMENT '删除标志',
    remark      VARCHAR(500)                                               DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (file_id),
    UNIQUE KEY uk_file_object (bucket_name, object_key),
    KEY idx_file_owner (owner_id, del_flag, trash_time, upload_time),
    KEY idx_file_list (del_flag, trash_time, upload_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文件资源';

-- 2026-12-17 同一文件可被多个业务记录引用，同一记录中重复出现只计一次。回收前按文件编号检查引用。
CREATE TABLE IF NOT EXISTS sys_file_reference
(
    reference_id  VARCHAR(32) NOT NULL COMMENT '引用编号',
    file_id       VARCHAR(32) NOT NULL COMMENT '文件编号',
    business_type VARCHAR(24) NOT NULL COMMENT '业务类型',
    business_id   VARCHAR(32) NOT NULL COMMENT '业务编号',
    version       INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_by     VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建者',
    create_time   DATETIME(3) NOT NULL COMMENT '创建时间',
    update_by     VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新者',
    update_time   DATETIME(3) NOT NULL COMMENT '更新时间',
    del_flag      CHAR(1)     NOT NULL DEFAULT '0' COMMENT '删除标志',
    remark        VARCHAR(500)         DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (reference_id),
    UNIQUE KEY uk_file_reference (file_id, business_type, business_id),
    KEY idx_file_business (business_type, business_id, del_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文件引用';

-- 2026-12-17 系统工具下的两个页面，按钮权限按操作区分。沿用业务表单的既有上传权限，不自动给角色提权。
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, route_name, is_cache,
                      menu_type, perms, icon, create_by, create_time)
SELECT m.title,
       p.menu_id,
       m.sort_no,
       m.route,
       m.component,
       m.route_name,
       1,
       'C',
       m.perms,
       m.icon,
       'admin',
       NOW()
FROM sys_menu p
         CROSS JOIN (SELECT '文件资源中心'     title,
                            4                  sort_no,
                            'files'            route,
                            'tool/files'       component,
                            'FileResources'    route_name,
                            'system:file:list' perms,
                            'folder'           icon
                     UNION ALL
                     SELECT '上传任务', 5, 'uploads', 'tool/uploads', 'UploadTasks', 'system:upload:list', 'upload') m
WHERE p.path = 'tool'
  AND p.parent_id = 0
  AND p.menu_type = 'M'
  AND NOT EXISTS (SELECT 1 FROM sys_menu existing WHERE existing.perms = m.perms);

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, menu_type, perms, icon, create_by, create_time)
SELECT m.title,
       p.menu_id,
       m.sort_no,
       '#',
       'F',
       m.perms,
       '#',
       'admin',
       NOW()
FROM sys_menu p
         CROSS JOIN (SELECT '文件上传' title, 1 sort_no, 'system:file:upload' perms
                     UNION ALL
                     SELECT '预览与下载', 2, 'system:file:download'
                     UNION ALL
                     SELECT '文件重命名', 3, 'system:file:rename'
                     UNION ALL
                     SELECT '移入回收站', 4, 'system:file:remove'
                     UNION ALL
                     SELECT '恢复文件', 5, 'system:file:restore'
                     UNION ALL
                     SELECT '彻底删除', 6, 'system:file:purge'
                     UNION ALL
                     SELECT '跨用户管理', 7, 'system:file:manage') m
WHERE p.perms = 'system:file:list'
  AND NOT EXISTS (SELECT 1 FROM sys_menu existing WHERE existing.perms = m.perms);

-- 2026-12-24 在系统标识与调用日志业务变更.sql 之后执行。先备份以下三张表，选中目标库，低峰期在同一连接中完整执行。
-- 文件、审计表与若依系统表可能采用不同的默认排序规则，数值编号改为字符串后，跨表等值比较会报 MySQL 1267。
-- 以现有系统主键为准，避免在不同环境中写死 utf8mb4_unicode_ci 或 utf8mb4_0900_ai_ci。
-- 只调整关联编号，保留原有值、空值约束、索引和注释。文件对象键、文件编号和审计事件编号不变。
SET @system_id_type = (SELECT CONCAT('VARCHAR(32) CHARACTER SET ', CHARACTER_SET_NAME, ' COLLATE ', COLLATION_NAME)
                       FROM information_schema.COLUMNS
                       WHERE TABLE_SCHEMA = DATABASE()
                         AND TABLE_NAME = 'sys_user'
                         AND COLUMN_NAME = 'user_id'
                         AND DATA_TYPE = 'varchar'
                         AND CHARACTER_MAXIMUM_LENGTH = 32);

-- 资源列表按上传人关联 sys_user.user_id。
SET @id_ddl = CONCAT('ALTER TABLE sys_file_resource MODIFY COLUMN owner_id ',
                     @system_id_type, ' NOT NULL COMMENT ''上传人编号''');
PREPARE align_id FROM @id_ddl;
EXECUTE align_id;
DEALLOCATE PREPARE align_id;

-- 文件的业务引用按头像、公告分别关联 sys_user.user_id、sys_notice.notice_id。
SET @id_ddl = CONCAT('ALTER TABLE sys_file_reference MODIFY COLUMN business_id ',
                     @system_id_type, ' NOT NULL COMMENT ''业务编号''');
PREPARE align_id FROM @id_ddl;
EXECUTE align_id;
DEALLOCATE PREPARE align_id;

-- 审计查询按业务对象、角色和部门判断记录是否存在以及当前用户的数据范围。
SET @id_ddl = CONCAT('ALTER TABLE sys_change_log ',
                     'MODIFY COLUMN actor_id ', @system_id_type, ' NOT NULL COMMENT ''操作人编号'', ',
                     'MODIFY COLUMN object_id ', @system_id_type, ' NOT NULL COMMENT ''记录编号'', ',
                     'MODIFY COLUMN dept_id ', @system_id_type, ' DEFAULT NULL COMMENT ''变更时用户所属部门'', ',
                     'MODIFY COLUMN linked_role_id ', @system_id_type,
                     ' DEFAULT NULL COMMENT ''授权关系涉及的角色编号''');
PREPARE align_id FROM @id_ddl;
EXECUTE align_id;
DEALLOCATE PREPARE align_id;

-- 校验结果应有 7 行，六个关联列与 sys_user.user_id 的字符集和排序规则应完全一致。
SELECT TABLE_NAME, COLUMN_NAME, CHARACTER_SET_NAME, COLLATION_NAME
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND ((TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'user_id')
    OR (TABLE_NAME = 'sys_file_resource' AND COLUMN_NAME = 'owner_id')
    OR (TABLE_NAME = 'sys_file_reference' AND COLUMN_NAME = 'business_id')
    OR (TABLE_NAME = 'sys_change_log' AND COLUMN_NAME IN ('actor_id', 'object_id', 'dept_id', 'linked_role_id')))
ORDER BY TABLE_NAME, COLUMN_NAME;
