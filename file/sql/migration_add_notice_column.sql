-- SQL migration: add notice column to im_room if missing
ALTER TABLE `im_room` ADD COLUMN `notice` TEXT DEFAULT NULL;