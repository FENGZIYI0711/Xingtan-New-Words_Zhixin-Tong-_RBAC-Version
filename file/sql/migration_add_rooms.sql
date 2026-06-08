-- SQL migration: 添加房间表和消息表 room_id 字段
-- 注意：现有消息不重要，因此我们把 room_id 设为可空，新消息必须带 room_id

BEGIN;

-- 新增 im_room 表
CREATE TABLE IF NOT EXISTS `im_room` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `owner_id` INT NOT NULL,
  `is_private` TINYINT(1) NOT NULL DEFAULT 0,
  `invite_code` VARCHAR(64),
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 新增 im_room_user 表（记录房间成员）
CREATE TABLE IF NOT EXISTS `im_room_user` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `room_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `joined_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_room` (`room_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 在 imgroup 表上新增 room_id 字段（可空，兼容现有数据）
-- 先检查列是否存在，不存在才添加
SET @dbname = DATABASE();
SET @tablename = 'imgroup';
SET @columnname = 'room_id';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) = 0,
  CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' INT DEFAULT NULL;'),
  'SELECT 1;'
));
PREPARE stmt FROM @preparedStatement;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

COMMIT;
