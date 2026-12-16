-- 2026-12-16 OSS 完整 HTTPS 地址可能超过原头像字段的 100 字符。
ALTER TABLE sys_user
    MODIFY COLUMN avatar VARCHAR(512) DEFAULT '' COMMENT '头像地址';

-- 2026-12-17 统一逻辑删除值，迁移原删除标记并更新字段说明。未删除记录保留 0。
ALTER TABLE sys_user
    MODIFY COLUMN del_flag CHAR(1) DEFAULT '0' COMMENT '是否删除（0否 1是）';
ALTER TABLE sys_role
    MODIFY COLUMN del_flag CHAR(1) DEFAULT '0' COMMENT '是否删除（0否 1是）';
ALTER TABLE sys_dept
    MODIFY COLUMN del_flag CHAR(1) DEFAULT '0' COMMENT '是否删除（0否 1是）';

START TRANSACTION;
UPDATE sys_user
SET del_flag = '1'
WHERE del_flag = '2';
UPDATE sys_role
SET del_flag = '1'
WHERE del_flag = '2';
UPDATE sys_dept
SET del_flag = '1'
WHERE del_flag = '2';
COMMIT;
