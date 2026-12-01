-- Reversa de ubica_estatus.sql: quita la llave y el índice y deja Estatus como estaba (INT NULL, sin default).
SET @fk := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
             WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_ubica' AND CONSTRAINT_NAME = 'fk_ubica_estatus');
SET @sql := IF(@fk = 1, 'ALTER TABLE tb_ubica DROP FOREIGN KEY fk_ubica_estatus', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
ALTER TABLE tb_ubica DROP INDEX IF EXISTS idx_ubica_estatus, MODIFY COLUMN Estatus INT(11) NULL DEFAULT NULL;
