-- SQL migration: add room_no column to im_room for 9-digit room numbers
BEGIN;

-- 添加列
ALTER TABLE `im_room` ADD COLUMN `room_no` INT DEFAULT NULL;

-- 创建唯一索引（先检查是否存在）
SET @dbname = DATABASE();
SET @tablename = 'im_room';
SET @indexname = 'idx_room_room_no';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS 
   WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND INDEX_NAME = @indexname) = 0,
  CONCAT('CREATE UNIQUE INDEX ', @indexname, ' ON ', @tablename, ' (`room_no`);'),
  'SELECT 1;'
));
PREPARE stmt FROM @preparedStatement;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

COMMIT;
