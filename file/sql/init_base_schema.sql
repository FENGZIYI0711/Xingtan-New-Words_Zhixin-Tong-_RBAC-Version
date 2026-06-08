-- 原项目基础表初始化脚本
-- 作用：创建运行项目所需的基础业务表：user、notice、imsingle、imgroup、log。
-- 执行方式示例：
-- mysql -uroot -p S-Tchat < file/sql/init_base_schema.sql

CREATE TABLE IF NOT EXISTS `user` (
  `id` INT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `name` VARCHAR(255) DEFAULT NULL COMMENT '姓名/用户名',
  `password` VARCHAR(255) DEFAULT NULL COMMENT '密码MD5',
  `sex` VARCHAR(20) DEFAULT NULL COMMENT '性别',
  `age` INT DEFAULT NULL COMMENT '年龄',
  `phone` VARCHAR(50) DEFAULT NULL COMMENT '电话',
  `role` VARCHAR(50) DEFAULT NULL COMMENT '旧版角色字段：ADMIN/TEACHER/STUDENT',
  `avatar` VARCHAR(512) DEFAULT NULL COMMENT '头像地址',
  `email` VARCHAR(255) DEFAULT NULL COMMENT '邮箱',
  `student_id` VARCHAR(100) DEFAULT NULL COMMENT '学号/工号',
  `class_name` VARCHAR(255) DEFAULT NULL COMMENT '班级',
  `office_location` VARCHAR(255) DEFAULT NULL COMMENT '办公地点',
  `last_read_group_id` INT DEFAULT NULL COMMENT '旧版群聊最后已读消息ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_name` (`name`),
  UNIQUE KEY `uk_user_student_id` (`student_id`),
  KEY `idx_user_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `notice` (
  `id` INT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `name` VARCHAR(255) DEFAULT NULL COMMENT '公告标题',
  `content` TEXT DEFAULT NULL COMMENT '公告内容',
  `time` VARCHAR(255) DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_notice_time` (`time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统公告表';

CREATE TABLE IF NOT EXISTS `imsingle` (
  `id` INT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `content` TEXT DEFAULT NULL COMMENT '消息内容',
  `fromuser` VARCHAR(255) DEFAULT NULL COMMENT '发送人，格式 ROLE_name',
  `fromavatar` VARCHAR(512) DEFAULT NULL COMMENT '发送人头像',
  `time` VARCHAR(255) DEFAULT NULL COMMENT '发送时间',
  `type` VARCHAR(50) DEFAULT NULL COMMENT '消息类型：text/img/file/invite/apply_friend等',
  `touser` VARCHAR(255) DEFAULT NULL COMMENT '接收人，格式 ROLE_name',
  `toavatar` VARCHAR(512) DEFAULT NULL COMMENT '接收人头像',
  `readed` INT DEFAULT 0 COMMENT '是否已读：0未读，1已读',
  PRIMARY KEY (`id`),
  KEY `idx_imsingle_from_to` (`fromuser`, `touser`),
  KEY `idx_imsingle_to_readed` (`touser`, `readed`),
  KEY `idx_imsingle_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='单聊消息表';

CREATE TABLE IF NOT EXISTS `imgroup` (
  `id` INT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `content` TEXT DEFAULT NULL COMMENT '消息内容',
  `name` VARCHAR(255) DEFAULT NULL COMMENT '发送人姓名',
  `avatar` VARCHAR(512) DEFAULT NULL COMMENT '发送人头像',
  `time` VARCHAR(255) DEFAULT NULL COMMENT '发送时间',
  `type` VARCHAR(50) DEFAULT NULL COMMENT '消息类型：text/img/file/join/leave等',
  `room_id` INT DEFAULT NULL COMMENT '群聊房间ID',
  PRIMARY KEY (`id`),
  KEY `idx_imgroup_room_id` (`room_id`),
  KEY `idx_imgroup_time` (`time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='群聊消息表';

CREATE TABLE IF NOT EXISTS `log` (
  `id` INT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `content` VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '内容',
  `time` VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '时间',
  `user` VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作人',
  `ip` VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'IP',
  PRIMARY KEY (`id`),
  KEY `idx_log_time` (`time`),
  KEY `idx_log_user` (`user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- 可选：初始化一个管理员账号。
-- 默认账号：admin001，默认密码：Admin@123456。
-- 密码字段是 Admin@123456 的 BCrypt 哈希。
INSERT INTO `user` (`name`, `password`, `role`, `avatar`, `email`, `student_id`)
SELECT 'admin', '$2a$12$Kh8OFj8Qqy9cuw0Fp7sQ3.9GrcbDTRPwykfhSx1vyqL8Qxf1bLmxW', 'ADMIN', '/files/qy-default.png', 'admin@example.com', 'admin001'
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `student_id` = 'admin001');

INSERT INTO `notice` (`name`, `content`, `time`)
SELECT '系统初始化公告', '系统基础表已初始化，可以开始使用 RBAC 文件访问控制功能。', NOW()
WHERE NOT EXISTS (SELECT 1 FROM `notice`);
