-- ============================================
-- 软件安全增强：审计哈希链 + 证书CN绑定
-- 执行前请备份数据库
-- ============================================

ALTER TABLE file_access_log
    ADD COLUMN hash VARCHAR(64) DEFAULT NULL COMMENT 'SHA-256审计哈希',
    ADD COLUMN previous_hash VARCHAR(64) DEFAULT NULL COMMENT '前一条日志的哈希',
    ADD COLUMN signature VARCHAR(64) DEFAULT NULL COMMENT 'HMAC-SHA256防伪签名';

ALTER TABLE `user`
    ADD COLUMN cert_cn VARCHAR(255) DEFAULT NULL COMMENT 'X.509客户端证书CN';
