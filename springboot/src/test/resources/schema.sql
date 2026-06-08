-- H2-compatible schema for integration tests (MySQL compatibility mode)
-- Seeds all 16 tables + RBAC roles/permissions + test user

CREATE ALIAS IF NOT EXISTS DATE_FORMAT FOR "com.example.testsupport.H2Functions.dateFormat";

CREATE TABLE IF NOT EXISTS `user` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) DEFAULT NULL,
  `password` VARCHAR(255) DEFAULT NULL,
  `sex` VARCHAR(20) DEFAULT NULL,
  `age` INT DEFAULT NULL,
  `phone` VARCHAR(50) DEFAULT NULL,
  `role` VARCHAR(50) DEFAULT NULL,
  `avatar` VARCHAR(512) DEFAULT NULL,
  `email` VARCHAR(255) DEFAULT NULL,
  `student_id` VARCHAR(100) DEFAULT NULL,
  `class_name` VARCHAR(255) DEFAULT NULL,
  `office_location` VARCHAR(255) DEFAULT NULL,
  `last_read_group_id` INT DEFAULT NULL,
  `cert_cn` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_name` (`name`),
  UNIQUE KEY `uk_user_student_id` (`student_id`)
);

CREATE TABLE IF NOT EXISTS `notice` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) DEFAULT NULL,
  `content` TEXT DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `imsingle` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `content` TEXT DEFAULT NULL,
  `fromuser` VARCHAR(255) DEFAULT NULL,
  `fromavatar` VARCHAR(512) DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  `type` VARCHAR(50) DEFAULT NULL,
  `touser` VARCHAR(255) DEFAULT NULL,
  `toavatar` VARCHAR(512) DEFAULT NULL,
  `readed` INT DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `imgroup` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `content` TEXT DEFAULT NULL,
  `name` VARCHAR(255) DEFAULT NULL,
  `avatar` VARCHAR(512) DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  `type` VARCHAR(50) DEFAULT NULL,
  `room_id` INT DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `log` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `content` VARCHAR(255) DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  `user` VARCHAR(255) DEFAULT NULL,
  `ip` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `friend` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT DEFAULT NULL,
  `friend_id` INT DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `im_room` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `owner_id` INT NOT NULL,
  `is_private` TINYINT NOT NULL DEFAULT 0,
  `invite_code` VARCHAR(64) DEFAULT NULL,
  `notice` TEXT DEFAULT NULL,
  `room_no` INT DEFAULT NULL,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `im_room_user` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `room_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `joined_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `last_read_msg_id` INT DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `rbac_role` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(100) NOT NULL,
  `description` VARCHAR(255) DEFAULT NULL,
  `enabled` TINYINT NOT NULL DEFAULT 1,
  `created_at` VARCHAR(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_role_code` (`code`)
);

CREATE TABLE IF NOT EXISTS `rbac_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(100) NOT NULL,
  `resource_type` VARCHAR(64) DEFAULT NULL,
  `action` VARCHAR(64) DEFAULT NULL,
  `description` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_permission_code` (`code`)
);

CREATE TABLE IF NOT EXISTS `rbac_user_role` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `role_id` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_user_role` (`user_id`, `role_id`)
);

CREATE TABLE IF NOT EXISTS `rbac_role_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `role_id` INT NOT NULL,
  `permission_id` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rbac_role_permission` (`role_id`, `permission_id`)
);

CREATE TABLE IF NOT EXISTS `file_resource` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL,
  `original_name` VARCHAR(255) DEFAULT NULL,
  `type` VARCHAR(20) NOT NULL,
  `parent_id` INT DEFAULT NULL,
  `storage_name` VARCHAR(255) DEFAULT NULL,
  `storage_path` VARCHAR(512) DEFAULT NULL,
  `content_type` VARCHAR(128) DEFAULT NULL,
  `size` BIGINT DEFAULT 0,
  `owner_id` INT DEFAULT NULL,
  `visibility` VARCHAR(32) DEFAULT 'PRIVATE',
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `created_at` VARCHAR(32) DEFAULT NULL,
  `updated_at` VARCHAR(32) DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `file_access_log` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT DEFAULT NULL,
  `username` VARCHAR(100) DEFAULT NULL,
  `resource_id` INT DEFAULT NULL,
  `resource_name` VARCHAR(255) DEFAULT NULL,
  `action` VARCHAR(64) DEFAULT NULL,
  `allowed` TINYINT NOT NULL DEFAULT 1,
  `reason` VARCHAR(255) DEFAULT NULL,
  `ip` VARCHAR(64) DEFAULT NULL,
  `time` VARCHAR(32) DEFAULT NULL,
  `hash` VARCHAR(255) DEFAULT NULL,
  `previous_hash` VARCHAR(255) DEFAULT NULL,
  `signature` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `file_resource_permission` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `resource_id` INT NOT NULL,
  `role_id` INT NOT NULL,
  `permission_id` INT NOT NULL,
  `created_at` VARCHAR(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_resource_permission` (`resource_id`, `role_id`, `permission_id`)
);

CREATE TABLE IF NOT EXISTS `file_share_link` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `resource_id` INT NOT NULL,
  `token` VARCHAR(64) NOT NULL,
  `access_code` VARCHAR(32) DEFAULT NULL,
  `expire_at` VARCHAR(32) DEFAULT NULL,
  `max_downloads` INT NOT NULL DEFAULT 0,
  `download_count` INT NOT NULL DEFAULT 0,
  `allow_anonymous` TINYINT NOT NULL DEFAULT 1,
  `enabled` TINYINT NOT NULL DEFAULT 1,
  `created_by` INT DEFAULT NULL,
  `created_at` VARCHAR(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_share_link_token` (`token`)
);

-- Seed test user (password: TestPass123!, BCrypt $2a$ variant for Spring compat)
INSERT INTO `user` (`id`, `name`, `password`, `sex`, `age`, `role`, `phone`, `email`, `student_id`)
VALUES (1, 'TestAdmin', '$2a$12$f6QNW2MQwyK69TgAt0tKMudVe/ukDc5gdTllY.hpUMwDJR1qrElSW', 'Male', 30, 'ADMIN', '13800000000', 'test@test.com', 'test001');

INSERT INTO `user` (`id`, `name`, `password`, `sex`, `age`, `role`, `phone`, `email`, `student_id`)
VALUES (2, 'TestStudent', '$2a$12$f6QNW2MQwyK69TgAt0tKMudVe/ukDc5gdTllY.hpUMwDJR1qrElSW', 'Female', 20, 'STUDENT', '13800000001', 'student@test.com', 'student001');

INSERT INTO `user` (`id`, `name`, `password`, `sex`, `age`, `role`, `phone`, `email`, `student_id`)
VALUES (3, 'TestTeacher', '$2a$12$f6QNW2MQwyK69TgAt0tKMudVe/ukDc5gdTllY.hpUMwDJR1qrElSW', 'Male', 35, 'TEACHER', '13800000002', 'teacher@test.com', 'teacher001');

-- Seed RBAC roles
INSERT INTO `rbac_role` (`id`, `code`, `name`, `description`, `enabled`, `created_at`) VALUES
(1, 'SUPER_ADMIN',  'Super Admin',      'Full system access',       1, '2024-01-01'),
(2, 'SECURITY_ADMIN','Security Admin',   'Security and audit admin', 1, '2024-01-01'),
(3, 'FILE_ADMIN',    'File Admin',       'File resource manager',    1, '2024-01-01'),
(4, 'TEACHER',       'Teacher',          'Course resource manager',  1, '2024-01-01'),
(5, 'ASSISTANT',     'Assistant',        'Assistant to teacher',     1, '2024-01-01'),
(6, 'STUDENT',       'Student',          'Student access',           1, '2024-01-01'),
(7, 'GUEST',         'Guest',            'Guest access only',        1, '2024-01-01');

-- Seed RBAC permissions
INSERT INTO `rbac_permission` (`id`, `code`, `name`, `resource_type`, `action`, `description`) VALUES
(1,  'FILE_READ',            'File Read',         'FILE',  'READ',              'Read/preview files'),
(2,  'FILE_DOWNLOAD',        'File Download',     'FILE',  'DOWNLOAD',          'Download files'),
(3,  'FILE_UPLOAD',          'File Upload',       'FILE',  'UPLOAD',            'Upload files'),
(4,  'FILE_CREATE',          'File Create',       'FILE',  'CREATE',            'Create folders'),
(5,  'FILE_UPDATE',          'File Update',       'FILE',  'UPDATE',            'Update files'),
(6,  'FILE_DELETE',          'File Delete',       'FILE',  'DELETE',            'Delete files'),
(7,  'ROLE_MANAGE',          'Role Manage',       'RBAC',  'ROLE_MANAGE',       'Manage roles'),
(8,  'PERMISSION_MANAGE',    'Permission Manage', 'RBAC',  'PERMISSION_MANAGE', 'Assign permissions'),
(9,  'AUDIT_VIEW',           'Audit View',        'AUDIT', 'VIEW',             'View audit logs');

-- Assign test admin user (id=1) to SUPER_ADMIN role
INSERT INTO `rbac_user_role` (`id`, `user_id`, `role_id`) VALUES (1, 1, 1);

-- Assign all permissions to SUPER_ADMIN
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(1, 1, 1), (2, 1, 2), (3, 1, 3), (4, 1, 4), (5, 1, 5), (6, 1, 6), (7, 1, 7), (8, 1, 8), (9, 1, 9);

-- Assign limited permissions to SECURITY_ADMIN
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(10, 2, 1), (11, 2, 7), (12, 2, 8), (13, 2, 9);

-- Assign file permissions to FILE_ADMIN
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(14, 3, 1), (15, 3, 2), (16, 3, 3), (17, 3, 4), (18, 3, 5), (19, 3, 6), (20, 3, 9);

-- Assign TEACHER permissions
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(21, 4, 1), (22, 4, 2), (23, 4, 3), (24, 4, 4), (25, 4, 5), (26, 4, 6), (27, 4, 9);

-- Assign ASSISTANT permissions
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(28, 5, 1), (29, 5, 2), (30, 5, 3), (31, 5, 4), (32, 5, 5);

-- Assign STUDENT permissions
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(33, 6, 1), (34, 6, 2), (35, 6, 3);

-- Assign GUEST permissions
INSERT INTO `rbac_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(36, 7, 1), (37, 7, 2);

-- Seed file resources for testing
INSERT INTO `file_resource` (`id`, `name`, `original_name`, `type`, `parent_id`, `size`, `owner_id`, `visibility`, `deleted`, `created_at`, `updated_at`)
VALUES (1, 'root-folder', 'root-folder', 'FOLDER', NULL, 0, 1, 'PRIVATE', 0, '2024-01-01', '2024-01-01');

INSERT INTO `file_resource` (`id`, `name`, `original_name`, `type`, `parent_id`, `storage_path`, `content_type`, `size`, `owner_id`, `visibility`, `deleted`, `created_at`, `updated_at`)
VALUES (2, 'test-file.txt', 'test-file.txt', 'FILE', 1, 'src/test/resources/test-file.txt', 'text/plain', 1024, 1, 'PRIVATE', 0, '2024-01-01', '2024-01-01');

INSERT INTO `file_resource` (`id`, `name`, `original_name`, `type`, `parent_id`, `size`, `owner_id`, `visibility`, `deleted`, `created_at`, `updated_at`)
VALUES (3, 'deleted-file.txt', 'deleted-file.txt', 'FILE', 1, 512, 1, 'PRIVATE', 1, '2024-01-01', '2024-01-01');

INSERT INTO `file_resource` (`id`, `name`, `original_name`, `type`, `parent_id`, `size`, `owner_id`, `visibility`, `deleted`, `created_at`, `updated_at`)
VALUES (4, 'student-file.txt', 'student-file.txt', 'FILE', 1, 256, 2, 'PRIVATE', 0, '2024-01-01', '2024-01-01');

-- Seed share link for testing
INSERT INTO `file_share_link` (`id`, `resource_id`, `token`, `access_code`, `expire_at`, `max_downloads`, `download_count`, `allow_anonymous`, `enabled`, `created_by`, `created_at`)
VALUES (1, 2, 'test-share-token-001', '1234', '2099-12-31', 10, 0, 1, 1, 1, '2024-01-01');

INSERT INTO `file_share_link` (`id`, `resource_id`, `token`, `access_code`, `expire_at`, `max_downloads`, `download_count`, `allow_anonymous`, `enabled`, `created_by`, `created_at`)
VALUES (2, 2, 'expired-share-token', NULL, '2020-01-01', 0, 0, 1, 1, 1, '2024-01-01');

INSERT INTO `file_share_link` (`id`, `resource_id`, `token`, `access_code`, `expire_at`, `max_downloads`, `download_count`, `allow_anonymous`, `enabled`, `created_by`, `created_at`)
VALUES (3, 2, 'limit-share-token', NULL, '2099-12-31', 5, 5, 1, 1, 1, '2024-01-01');

INSERT INTO `file_share_link` (`id`, `resource_id`, `token`, `access_code`, `expire_at`, `max_downloads`, `download_count`, `allow_anonymous`, `enabled`, `created_by`, `created_at`)
VALUES (4, 2, 'disabled-share-token', NULL, '2099-12-31', 0, 0, 1, 0, 1, '2024-01-01');

INSERT INTO `file_share_link` (`id`, `resource_id`, `token`, `access_code`, `expire_at`, `max_downloads`, `download_count`, `allow_anonymous`, `enabled`, `created_by`, `created_at`)
VALUES (5, 2, 'no-anon-share-token', NULL, '2099-12-31', 0, 0, 0, 1, 1, '2024-01-01');

-- Seed file access log entries
INSERT INTO `file_access_log` (`id`, `user_id`, `username`, `resource_id`, `resource_name`, `action`, `allowed`, `reason`, `ip`, `time`)
VALUES (1, 1, 'TestAdmin', 2, 'test-file.txt', 'FILE_UPLOAD', 1, 'test', '127.0.0.1', '2024-01-01 12:00:00');

INSERT INTO `file_access_log` (`id`, `user_id`, `username`, `resource_id`, `resource_name`, `action`, `allowed`, `reason`, `ip`, `time`)
VALUES (2, 2, 'TestStudent', 2, 'test-file.txt', 'FILE_READ', 0, 'permission denied', '127.0.0.1', '2024-01-01 12:01:00');
