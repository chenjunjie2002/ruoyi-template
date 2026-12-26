-- 2026-12-18 停机并备份后执行。本脚本排在原始初始化和既有 OSS、变更审计、文件资源中心、通用前端基础设施增量之后。
-- 保留已有编号与 0 根节点，移除自增，新增记录由 MyBatis-Plus 分配字符串雪花 ID。
-- 同时修改全部逻辑外键，原有索引和四个关系表的复合主键不变。地区、调度、代码生成不在迁移范围内。

ALTER TABLE sys_change_log
    MODIFY COLUMN actor_id VARCHAR(32) NOT NULL COMMENT '操作人编号',
    MODIFY COLUMN object_id VARCHAR(32) NOT NULL COMMENT '记录编号',
    MODIFY COLUMN dept_id VARCHAR(32) DEFAULT NULL COMMENT '变更时用户所属部门',
    MODIFY COLUMN linked_role_id VARCHAR(32) DEFAULT NULL COMMENT '授权关系涉及的角色编号';

ALTER TABLE sys_config
    MODIFY COLUMN config_id VARCHAR(32) NOT NULL COMMENT '参数主键';

ALTER TABLE sys_dept
    MODIFY COLUMN dept_id VARCHAR(32) NOT NULL COMMENT '部门id',
    MODIFY COLUMN parent_id VARCHAR(32) DEFAULT '0' COMMENT '父部门id',
    MODIFY COLUMN ancestors VARCHAR(2048) DEFAULT '' COMMENT '祖级列表，容纳多层雪花 ID';

ALTER TABLE sys_dict_data
    MODIFY COLUMN dict_code VARCHAR(32) NOT NULL COMMENT '字典编码';

ALTER TABLE sys_dict_type
    MODIFY COLUMN dict_id VARCHAR(32) NOT NULL COMMENT '字典主键';

ALTER TABLE sys_file_resource
    MODIFY COLUMN owner_id VARCHAR(32) NOT NULL COMMENT '上传人编号';

ALTER TABLE sys_logininfor
    MODIFY COLUMN info_id VARCHAR(32) NOT NULL COMMENT '访问ID';

ALTER TABLE sys_menu
    MODIFY COLUMN menu_id VARCHAR(32) NOT NULL COMMENT '菜单ID',
    MODIFY COLUMN parent_id VARCHAR(32) DEFAULT '0' COMMENT '父菜单ID';

ALTER TABLE sys_notice
    MODIFY COLUMN notice_id VARCHAR(32) NOT NULL COMMENT '公告ID';

ALTER TABLE sys_notice_read
    MODIFY COLUMN read_id VARCHAR(32) NOT NULL COMMENT '已读主键',
    MODIFY COLUMN notice_id VARCHAR(32) NOT NULL COMMENT '公告id',
    MODIFY COLUMN user_id VARCHAR(32) NOT NULL COMMENT '用户id';

ALTER TABLE sys_post
    MODIFY COLUMN post_id VARCHAR(32) NOT NULL COMMENT '岗位ID';

ALTER TABLE sys_role
    MODIFY COLUMN role_id VARCHAR(32) NOT NULL COMMENT '角色ID';

ALTER TABLE sys_role_dept
    MODIFY COLUMN role_id VARCHAR(32) NOT NULL COMMENT '角色ID',
    MODIFY COLUMN dept_id VARCHAR(32) NOT NULL COMMENT '部门ID';

ALTER TABLE sys_role_menu
    MODIFY COLUMN role_id VARCHAR(32) NOT NULL COMMENT '角色ID',
    MODIFY COLUMN menu_id VARCHAR(32) NOT NULL COMMENT '菜单ID';

ALTER TABLE sys_user
    MODIFY COLUMN user_id VARCHAR(32) NOT NULL COMMENT '用户ID',
    MODIFY COLUMN dept_id VARCHAR(32) DEFAULT NULL COMMENT '部门ID';

ALTER TABLE sys_user_post
    MODIFY COLUMN user_id VARCHAR(32) NOT NULL COMMENT '用户ID',
    MODIFY COLUMN post_id VARCHAR(32) NOT NULL COMMENT '岗位ID';

ALTER TABLE sys_user_role
    MODIFY COLUMN user_id VARCHAR(32) NOT NULL COMMENT '用户ID',
    MODIFY COLUMN role_id VARCHAR(32) NOT NULL COMMENT '角色ID';

-- 2026-12-18 每次控制层或 Feign 方法调用一个节点，保存实际父节点和分支内前序节点。
-- 原操作时间索引沿用，按开始时间排序。报文使用长文本，流式文件仅保留元信息。
ALTER TABLE sys_oper_log
    MODIFY COLUMN oper_id VARCHAR(32) NOT NULL COMMENT '日志主键，亦为节点编号',
    MODIFY COLUMN oper_time DATETIME(3) DEFAULT NULL COMMENT '调用开始时间',
    MODIFY COLUMN oper_url TEXT COMMENT '请求地址',
    MODIFY COLUMN method VARCHAR(512) DEFAULT '' COMMENT '方法名称',
    MODIFY COLUMN oper_param LONGTEXT COMMENT '请求参数',
    MODIFY COLUMN json_result LONGTEXT COMMENT '响应体',
    MODIFY COLUMN error_msg LONGTEXT COMMENT '异常信息',
    ADD COLUMN trace_id         VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT '调用链编号',
    ADD COLUMN parent_oper_id   VARCHAR(32)                                            DEFAULT NULL COMMENT '实际父节点',
    ADD COLUMN previous_oper_id VARCHAR(32)                                            DEFAULT NULL COMMENT '分支内前序节点',
    ADD COLUMN log_source       VARCHAR(16) NOT NULL DEFAULT 'CONTROLLER' COMMENT '日志来源',
    ADD COLUMN service_name     VARCHAR(255)                                           DEFAULT NULL COMMENT '服务名称',
    ADD COLUMN request_headers  LONGTEXT COMMENT '请求头',
    ADD COLUMN request_body     LONGTEXT COMMENT '请求体',
    ADD COLUMN response_headers LONGTEXT COMMENT '响应头',
    ADD COLUMN http_status      INT                                                    DEFAULT NULL COMMENT 'HTTP 状态码',
    ADD COLUMN business_code    INT                                                    DEFAULT NULL COMMENT '业务返回码',
    ADD COLUMN clearable        TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '是否允许清除（1是 0否）',
    ADD INDEX idx_oper_trace_time (trace_id, oper_time, oper_id);

-- 历史记录各自形成独立调用链，不推测历史关联。
UPDATE sys_oper_log
SET trace_id = oper_id
WHERE trace_id IS NULL;
ALTER TABLE sys_oper_log
    MODIFY COLUMN trace_id VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '调用链编号';
