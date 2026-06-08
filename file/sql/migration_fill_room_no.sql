-- SQL migration: populate room_no for existing rows where room_no IS NULL
-- This script uses a stored procedure to loop and assign unique 9-digit numbers
/*
DELIMITER $$
CREATE PROCEDURE fill_room_no()
BEGIN
  DECLARE done INT DEFAULT 0;
  DECLARE rid INT;
  DECLARE cur CURSOR FOR SELECT id FROM im_room WHERE room_no IS NULL;
  DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;
  OPEN cur;
  read_loop: LOOP
    FETCH cur INTO rid;
    IF done = 1 THEN
      LEAVE read_loop;
    END IF;
    SET @num = FLOOR(RAND() * 900000000) + 100000000;
    -- ensure uniqueness
    WHILE (SELECT COUNT(1) FROM im_room WHERE room_no = @num) > 0 DO
      SET @num = FLOOR(RAND() * 900000000) + 100000000;
    END WHILE;
    UPDATE im_room SET room_no = @num WHERE id = rid;
  END LOOP;
  CLOSE cur;
END$$

CALL fill_room_no();
DROP PROCEDURE IF EXISTS fill_room_no; 
DELIMITER ;
*/
