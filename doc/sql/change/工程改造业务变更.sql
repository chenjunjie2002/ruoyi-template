-- 2026-12-26 工程改造。适用于 doc/sql/init.sql 的 ruoyi_template，MySQL 8.0.36。
-- 停止写入并完成全库备份后仅执行一次。DDL 隐式提交，失败时恢复备份。
-- 检查字典孤立引用及系统表关联，发现异常先核实修复。时间缺失按历史业务时间、另一审计时间、迁移时间顺序补齐。
SELECT d.dict_code
FROM sys_dict_data d
         LEFT JOIN sys_dict_type t ON t.dict_type = d.dict_type
WHERE t.dict_id IS NULL;

-- 先单独执行这两项检查，要求上面的孤立字典行为空、以下重复分组数全部为 0。
SELECT 'sys_user.user_name' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_user WHERE COALESCE(del_flag, '0') = '0' GROUP BY user_name HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_user.phonenumber' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1
      FROM sys_user
      WHERE COALESCE(del_flag, '0') = '0' AND phonenumber <> ''
      GROUP BY phonenumber
      HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_user.email' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1
      FROM sys_user
      WHERE COALESCE(del_flag, '0') = '0' AND email <> ''
      GROUP BY email
      HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_role.role_key' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_role WHERE COALESCE(del_flag, '0') = '0' GROUP BY role_key HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_role.role_name' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_role WHERE COALESCE(del_flag, '0') = '0' GROUP BY role_name HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_post.post_code' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_post GROUP BY post_code HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_post.post_name' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_post GROUP BY post_name HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_dept.dept_name' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1
      FROM sys_dept
      WHERE COALESCE(del_flag, '0') = '0'
      GROUP BY parent_id, dept_name
      HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_menu.menu_name' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_menu GROUP BY parent_id, menu_name HAVING COUNT(*) > 1) conflicts
UNION ALL
SELECT 'sys_config.config_key' AS business_key, COUNT(*) AS duplicate_groups
FROM (SELECT 1 FROM sys_config GROUP BY config_key HAVING COUNT(*) > 1) conflicts;

SET @migration_time = CURRENT_TIMESTAMP(3);

-- sys_change_log
ALTER TABLE sys_change_log
    CHANGE COLUMN `actor_id` sys_user_id varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作人编号，关联 sys_user.id',
    CHANGE COLUMN `dept_id` sys_dept_id varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '变更时用户所属部门，关联 sys_dept.id',
    CHANGE COLUMN `linked_role_id` sys_role_id varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '授权关系涉及的角色编号，关联 sys_role.id',
    RENAME COLUMN `change_id` TO id,
    ADD COLUMN version int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号';

-- sys_config
UPDATE sys_config
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_config
    RENAME COLUMN `config_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）';

-- sys_dept
UPDATE sys_dept
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time),
    del_flag    = COALESCE(del_flag, '0')
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL
   OR del_flag IS NULL;
ALTER TABLE sys_dept
    CHANGE COLUMN `parent_id` sys_dept_id varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT '父部门id，关联 sys_dept.id',
    RENAME COLUMN `dept_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    MODIFY COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark  varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_dict_data
UPDATE sys_dict_data
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_dict_data
    ADD COLUMN sys_dict_type_id VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '字典类型，关联 sys_dict_type.id';
UPDATE sys_dict_data d JOIN sys_dict_type t ON t.dict_type = d.dict_type
SET d.sys_dict_type_id = t.dict_id
WHERE d.sys_dict_type_id IS NULL;
ALTER TABLE sys_dict_data
    MODIFY COLUMN sys_dict_type_id VARCHAR(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典类型，关联 sys_dict_type.id';
ALTER TABLE sys_dict_data
    RENAME COLUMN `dict_code` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    DROP INDEX uk_dict_type_value,
    DROP COLUMN dict_type,
    ADD UNIQUE INDEX uk_dict_type_value (sys_dict_type_id, dict_value, (IF(del_flag = '0', 1, NULL)));

-- sys_dict_type
UPDATE sys_dict_type
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_dict_type
    RENAME COLUMN `dict_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    DROP INDEX dict_type,
    ADD UNIQUE INDEX uk_dict_type (dict_type, (IF(del_flag = '0', 1, NULL)));

-- sys_file_reference
ALTER TABLE sys_file_reference
    CHANGE COLUMN `file_id` sys_file_resource_id varchar(32) NOT NULL COMMENT '文件编号，关联 sys_file_resource.id',
    RENAME COLUMN `reference_id` TO id;

-- sys_file_resource
ALTER TABLE sys_file_resource
    CHANGE COLUMN `owner_id` sys_user_id varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '上传人编号，关联 sys_user.id',
    RENAME COLUMN `file_id` TO id;

-- sys_holiday
-- 字段与主键已经符合要求。

-- sys_holiday_event
ALTER TABLE sys_holiday_event
    CHANGE COLUMN `holiday_id` sys_holiday_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '日期主键，关联 sys_holiday.id';

-- sys_logininfor
ALTER TABLE sys_logininfor
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_logininfor
SET create_time = COALESCE(create_time, login_time, @migration_time),
    update_time = COALESCE(update_time, login_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_logininfor
    RENAME COLUMN `info_id` TO id,
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_menu
UPDATE sys_menu
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_menu
    CHANGE COLUMN `parent_id` sys_menu_id varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT '父菜单ID，关联 sys_menu.id',
    RENAME COLUMN `menu_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）';

-- sys_notice
UPDATE sys_notice
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_notice
    RENAME COLUMN `notice_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    MODIFY COLUMN remark varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_notice_read
ALTER TABLE sys_notice_read
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_notice_read
SET create_time = COALESCE(create_time, read_time, @migration_time),
    update_time = COALESCE(update_time, read_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_notice_read
    CHANGE COLUMN `notice_id` sys_notice_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告id，关联 sys_notice.id',
    CHANGE COLUMN `user_id` sys_user_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户id，关联 sys_user.id',
    RENAME COLUMN `read_id` TO id,
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_oper_log
ALTER TABLE sys_oper_log
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_oper_log
SET create_time = COALESCE(create_time, oper_time, @migration_time),
    update_time = COALESCE(update_time, oper_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_oper_log
    CHANGE COLUMN `parent_oper_id` parent_sys_oper_log_id varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '实际父节点，关联 sys_oper_log.id',
    CHANGE COLUMN `previous_oper_id` previous_sys_oper_log_id varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分支内前序节点，关联 sys_oper_log.id',
    RENAME COLUMN `oper_id` TO id,
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_post
UPDATE sys_post
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time)
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_post
    RENAME COLUMN `post_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version  int     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）';

-- sys_region
ALTER TABLE sys_region
    CHANGE COLUMN `parent_code` sys_region_id char(6) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '上级代码（0为根），关联 sys_region.id',
    RENAME COLUMN `region_code` TO id;

-- sys_role
UPDATE sys_role
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time),
    del_flag    = COALESCE(del_flag, '0')
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL
   OR del_flag IS NULL;
ALTER TABLE sys_role
    RENAME COLUMN `role_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    MODIFY COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）';

-- sys_role_dept
ALTER TABLE sys_role_dept
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_role_dept
SET create_time = COALESCE(create_time, @migration_time),
    update_time = COALESCE(update_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_role_dept
    CHANGE COLUMN `role_id` sys_role_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色ID，关联 sys_role.id',
    CHANGE COLUMN `dept_id` sys_dept_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '部门ID，关联 sys_dept.id',
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_role_menu
ALTER TABLE sys_role_menu
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_role_menu
SET create_time = COALESCE(create_time, @migration_time),
    update_time = COALESCE(update_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_role_menu
    CHANGE COLUMN `role_id` sys_role_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色ID，关联 sys_role.id',
    CHANGE COLUMN `menu_id` sys_menu_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单ID，关联 sys_menu.id',
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_user
UPDATE sys_user
SET create_by   = COALESCE(create_by, ''),
    create_time = COALESCE(create_time, update_time, @migration_time),
    update_by   = COALESCE(update_by, ''),
    update_time = COALESCE(update_time, create_time, @migration_time),
    del_flag    = COALESCE(del_flag, '0')
WHERE create_by IS NULL
   OR create_time IS NULL
   OR update_by IS NULL
   OR update_time IS NULL
   OR del_flag IS NULL;
ALTER TABLE sys_user
    CHANGE COLUMN `dept_id` sys_dept_id varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门ID，关联 sys_dept.id',
    RENAME COLUMN `user_id` TO id,
    MODIFY COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version int NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    MODIFY COLUMN del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）';

-- sys_user_online
ALTER TABLE sys_user_online
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_user_online
SET create_time = COALESCE(create_time, start_timestamp, @migration_time),
    update_time = COALESCE(update_time, start_timestamp, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_user_online
    RENAME COLUMN `sessionId` TO id,
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_user_post
ALTER TABLE sys_user_post
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_user_post
SET create_time = COALESCE(create_time, @migration_time),
    update_time = COALESCE(update_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_user_post
    CHANGE COLUMN `user_id` sys_user_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户ID，关联 sys_user.id',
    CHANGE COLUMN `post_id` sys_post_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '岗位ID，关联 sys_post.id',
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- sys_user_role
ALTER TABLE sys_user_role
    ADD COLUMN create_time datetime(3) NULL,
    ADD COLUMN update_time datetime(3) NULL;
UPDATE sys_user_role
SET create_time = COALESCE(create_time, @migration_time),
    update_time = COALESCE(update_time, @migration_time)
WHERE create_time IS NULL
   OR update_time IS NULL;
ALTER TABLE sys_user_role
    CHANGE COLUMN `user_id` sys_user_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户ID，关联 sys_user.id',
    CHANGE COLUMN `role_id` sys_role_id varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色ID，关联 sys_role.id',
    ADD COLUMN create_by varchar(64) NOT NULL DEFAULT '' COMMENT '创建者',
    MODIFY COLUMN create_time datetime(3) NOT NULL COMMENT '创建时间',
    ADD COLUMN update_by varchar(64) NOT NULL DEFAULT '' COMMENT '修改者',
    MODIFY COLUMN update_time datetime(3) NOT NULL COMMENT '修改时间',
    ADD COLUMN version   int         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    ADD COLUMN del_flag  char(1)     NOT NULL DEFAULT '0' COMMENT '删除标志（0有效 1删除）',
    ADD COLUMN remark    varchar(500) DEFAULT NULL COMMENT '备注';

-- 只约束有效记录，允许已删除的业务键反复重建。空手机号和邮箱不参与唯一性判断。
ALTER TABLE sys_user
    ADD UNIQUE KEY uk_sys_user_user_name (user_name, (IF(del_flag = '0', 1, NULL))),
    ADD UNIQUE KEY uk_sys_user_phonenumber (phonenumber, (IF(del_flag = '0' AND phonenumber <> '', 1, NULL))),
    ADD UNIQUE KEY uk_sys_user_email (email, (IF(del_flag = '0' AND email <> '', 1, NULL)));
ALTER TABLE sys_post
    ADD UNIQUE KEY uk_sys_post_post_code (post_code, (IF(del_flag = '0', 1, NULL))),
    ADD UNIQUE KEY uk_sys_post_post_name (post_name, (IF(del_flag = '0', 1, NULL)));
ALTER TABLE sys_dept
    ADD UNIQUE KEY uk_sys_dept_dept_name (sys_dept_id, dept_name, (IF(del_flag = '0', 1, NULL)));
ALTER TABLE sys_role
    ADD UNIQUE KEY uk_sys_role_role_key (role_key, (IF(del_flag = '0', 1, NULL))),
    ADD UNIQUE KEY uk_sys_role_role_name (role_name, (IF(del_flag = '0', 1, NULL)));
ALTER TABLE sys_config
    ADD UNIQUE KEY uk_sys_config_config_key (config_key, (IF(del_flag = '0', 1, NULL)));
ALTER TABLE sys_menu
    ADD UNIQUE KEY uk_sys_menu_menu_name (sys_menu_id, menu_name, (IF(del_flag = '0', 1, NULL)));

-- 核对缺失公共字段，预期空集。
SELECT table_name
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name LIKE 'sys\_%'
  AND table_name NOT IN ('sys_job', 'sys_job_log')
GROUP BY table_name
HAVING SUM(column_name IN ('create_by', 'create_time', 'update_by', 'update_time', 'version', 'remark')) <> 6
    OR SUM(column_name = 'del_flag') <> IF(table_name IN ('sys_oper_log', 'sys_logininfor'), 0, 1);
