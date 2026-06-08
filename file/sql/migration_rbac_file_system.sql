-- RBAC 文件访问控制系统迁移脚本
-- 作用：新增角色、权限、用户角色、角色权限、文件资源、文件访问审计表，并写入默认角色权限。

CREATE TABLE IF NOT EXISTS `rbac_role` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL COMMENT '角色编码',
  `name` VARCHAR(100) NOT NULL COMMENT '角色名称',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '角色说明',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` VARCHAR(32) DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_role_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC角色表';

CREATE TABLE IF NOT EXISTS `rbac_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL COMMENT '权限编码',
  `name` VARCHAR(100) NOT NULL COMMENT '权限名称',
  `resource_type` VARCHAR(64) DEFAULT NULL COMMENT '资源类型',
  `action` VARCHAR(64) DEFAULT NULL COMMENT '操作',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '权限说明',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_permission_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC权限表';

CREATE TABLE IF NOT EXISTS `rbac_user_role` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL COMMENT '用户ID',
  `role_id` INT NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_user_role` (`user_id`, `role_id`),
  KEY `idx_rbac_user_role_user` (`user_id`),
  KEY `idx_rbac_user_role_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC用户角色关联表';

CREATE TABLE IF NOT EXISTS `rbac_role_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `role_id` INT NOT NULL COMMENT '角色ID',
  `permission_id` INT NOT NULL COMMENT '权限ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_role_permission` (`role_id`, `permission_id`),
  KEY `idx_rbac_role_permission_role` (`role_id`),
  KEY `idx_rbac_role_permission_permission` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC角色权限关联表';

CREATE TABLE IF NOT EXISTS `file_resource` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL COMMENT '显示名称',
  `original_name` VARCHAR(255) DEFAULT NULL COMMENT '原始文件名',
  `type` VARCHAR(20) NOT NULL COMMENT 'FILE/FOLDER',
  `parent_id` INT DEFAULT NULL COMMENT '父级目录ID',
  `storage_name` VARCHAR(255) DEFAULT NULL COMMENT '磁盘存储文件名',
  `storage_path` VARCHAR(512) DEFAULT NULL COMMENT '磁盘路径',
  `content_type` VARCHAR(128) DEFAULT NULL COMMENT 'MIME类型',
  `size` BIGINT DEFAULT 0 COMMENT '文件大小',
  `owner_id` INT DEFAULT NULL COMMENT '所有者用户ID',
  `visibility` VARCHAR(32) DEFAULT 'PRIVATE' COMMENT '可见范围',
  `deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
  `created_at` VARCHAR(32) DEFAULT NULL COMMENT '创建时间',
  `updated_at` VARCHAR(32) DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_file_resource_parent` (`parent_id`),
  KEY `idx_file_resource_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件资源表';

CREATE TABLE IF NOT EXISTS `file_access_log` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT DEFAULT NULL COMMENT '用户ID',
  `username` VARCHAR(100) DEFAULT NULL COMMENT '用户名',
  `resource_id` INT DEFAULT NULL COMMENT '资源ID',
  `resource_name` VARCHAR(255) DEFAULT NULL COMMENT '资源名称',
  `action` VARCHAR(64) DEFAULT NULL COMMENT '动作',
  `allowed` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许',
  `reason` VARCHAR(255) DEFAULT NULL COMMENT '说明',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '访问IP',
  `time` VARCHAR(32) DEFAULT NULL COMMENT '访问时间',
  PRIMARY KEY (`id`),
  KEY `idx_file_access_log_resource` (`resource_id`),
  KEY `idx_file_access_log_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件访问审计日志';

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

INSERT INTO `rbac_role` (`code`, `name`, `description`, `enabled`, `created_at`) VALUES
('SUPER_ADMIN', '超级管理员', '拥有系统所有权限', 1, NOW()),
('SECURITY_ADMIN', '安全管理员', '负责角色权限和审计管理', 1, NOW()),
('FILE_ADMIN', '文件管理员', '负责公共文件资源维护', 1, NOW()),
('TEACHER', '教师', '维护课程资源并管理教学文件', 1, NOW()),
('ASSISTANT', '助教', '协助教师上传和更新课程文件', 1, NOW()),
('STUDENT', '学生', '查看下载资源并提交个人文件', 1, NOW()),
('GUEST', '访客', '仅能访问公开资源', 1, NOW())
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `description` = VALUES(`description`), `enabled` = VALUES(`enabled`);

INSERT INTO `rbac_permission` (`code`, `name`, `resource_type`, `action`, `description`) VALUES
('FILE_READ', '文件读取/预览', 'FILE', 'READ', '查看目录、读取或预览文件'),
('FILE_DOWNLOAD', '文件下载', 'FILE', 'DOWNLOAD', '下载文件内容'),
('FILE_UPLOAD', '文件上传', 'FILE', 'UPLOAD', '上传文件'),
('FILE_CREATE', '新建文件夹', 'FILE', 'CREATE', '新建文件夹或资源节点'),
('FILE_UPDATE', '文件更新', 'FILE', 'UPDATE', '重命名、移动或更新文件'),
('FILE_DELETE', '文件删除', 'FILE', 'DELETE', '删除文件或文件夹'),
('ROLE_MANAGE', '角色管理', 'RBAC', 'ROLE_MANAGE', '创建、删除和维护角色'),
('PERMISSION_MANAGE', '权限分配', 'RBAC', 'PERMISSION_MANAGE', '为角色分配权限'),
('AUDIT_VIEW', '审计查看', 'AUDIT', 'VIEW', '查看文件访问审计日志')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `resource_type` = VALUES(`resource_type`), `action` = VALUES(`action`), `description` = VALUES(`description`);

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'SUPER_ADMIN';

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'SECURITY_ADMIN' AND p.code IN ('ROLE_MANAGE', 'PERMISSION_MANAGE', 'AUDIT_VIEW', 'FILE_READ');

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'FILE_ADMIN' AND p.code IN ('FILE_READ', 'FILE_DOWNLOAD', 'FILE_UPLOAD', 'FILE_CREATE', 'FILE_UPDATE', 'FILE_DELETE', 'AUDIT_VIEW');

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'TEACHER' AND p.code IN ('FILE_READ', 'FILE_DOWNLOAD', 'FILE_UPLOAD', 'FILE_CREATE', 'FILE_UPDATE', 'FILE_DELETE', 'AUDIT_VIEW');

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'ASSISTANT' AND p.code IN ('FILE_READ', 'FILE_DOWNLOAD', 'FILE_UPLOAD', 'FILE_CREATE', 'FILE_UPDATE');

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'STUDENT' AND p.code IN ('FILE_READ', 'FILE_DOWNLOAD', 'FILE_UPLOAD');

INSERT IGNORE INTO `rbac_role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `rbac_role` r JOIN `rbac_permission` p
WHERE r.code = 'GUEST' AND p.code IN ('FILE_READ', 'FILE_DOWNLOAD');

-- 将旧 user.role 字段迁移到新的 RBAC 用户角色表，便于兼容现有账号。
INSERT IGNORE INTO `rbac_user_role` (`user_id`, `role_id`)
SELECT u.id, r.id
FROM `user` u
JOIN `rbac_role` r ON r.code = CASE
  WHEN u.role = 'ADMIN' THEN 'SUPER_ADMIN'
  WHEN u.role = 'TEACHER' THEN 'TEACHER'
  WHEN u.role = 'STUDENT' THEN 'STUDENT'
  ELSE 'GUEST'
END;
