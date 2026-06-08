-- 文件分享链接与回收站能力迁移脚本
-- 回收站复用 file_resource.deleted 字段；本脚本新增分享链接表和必要索引。

CREATE TABLE IF NOT EXISTS `file_share_link` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `resource_id` INT NOT NULL COMMENT '分享的文件资源ID',
  `token` VARCHAR(64) NOT NULL COMMENT '分享链接令牌',
  `access_code` VARCHAR(32) DEFAULT NULL COMMENT '提取码',
  `expire_at` VARCHAR(32) DEFAULT NULL COMMENT '过期时间',
  `max_downloads` INT NOT NULL DEFAULT 0 COMMENT '最大下载次数，0表示不限',
  `download_count` INT NOT NULL DEFAULT 0 COMMENT '已下载次数',
  `allow_anonymous` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许匿名访问',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `created_by` INT DEFAULT NULL COMMENT '创建人用户ID',
  `created_at` VARCHAR(32) DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_share_link_token` (`token`),
  KEY `idx_file_share_link_resource` (`resource_id`),
  KEY `idx_file_share_link_creator` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件分享链接表';
