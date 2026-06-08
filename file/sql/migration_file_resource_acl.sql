-- 文件级权限控制增量脚本
-- 如果已经执行过 migration_rbac_file_system.sql 的旧版本，只需要再执行本脚本即可。

CREATE TABLE IF NOT EXISTS `file_resource_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `resource_id` INT NOT NULL COMMENT '文件/文件夹资源ID',
  `role_id` INT NOT NULL COMMENT '允许访问的角色ID',
  `permission_id` INT NOT NULL COMMENT '允许执行的权限ID',
  `created_at` VARCHAR(32) DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_resource_permission` (`resource_id`, `role_id`, `permission_id`),
  KEY `idx_file_resource_permission_resource` (`resource_id`),
  KEY `idx_file_resource_permission_role` (`role_id`),
  KEY `idx_file_resource_permission_permission` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件级角色权限表';
