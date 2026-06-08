-- Docker 首次初始化：将默认管理员密码设为 BCrypt(Admin@123456)
-- 学号 admin001，与 README 说明一致
UPDATE `user`
SET `password` = '$2a$12$Kh8OFj8Qqy9cuw0Fp7sQ3.9GrcbDTRPwykfhSx1vyqL8Qxf1bLmxW',
    `role` = 'ADMIN'
WHERE `student_id` = 'admin001';
