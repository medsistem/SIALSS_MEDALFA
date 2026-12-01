-- Reversa de estatus_lote.sql: quita la llave, las columnas F_IdEstatus y el catálogo. Se pierde el estado de cada lote.
SET @fk := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
             WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_lote' AND CONSTRAINT_NAME = 'fk_lote_estatus');
SET @sql := IF(@fk = 1, 'ALTER TABLE tb_lote DROP FOREIGN KEY fk_lote_estatus', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

ALTER TABLE tb_lote DROP INDEX IF EXISTS idx_lote_estatus, DROP COLUMN IF EXISTS F_IdEstatus;
ALTER TABLE tb_compratemp DROP COLUMN IF EXISTS F_IdEstatus;
DROP TABLE IF EXISTS tb_estatus_lote;
