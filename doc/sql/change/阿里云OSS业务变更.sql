-- 2026-12-16 OSS 完整 HTTPS 地址可能超过原头像字段的 100 字符。
ALTER TABLE sys_user MODIFY COLUMN avatar VARCHAR(512) DEFAULT '' COMMENT '头像地址';
