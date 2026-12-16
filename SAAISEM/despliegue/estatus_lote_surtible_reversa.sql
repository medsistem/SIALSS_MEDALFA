-- Reversa de estatus_lote_surtible.sql. Primero se regresa el WAR anterior (el nuevo consulta F_Surtible).
-- Se detiene sin cambiar nada si algún lote o captura usa RECHAZADO, DEVOLUCIÓN o RETIRO: cambie antes su estado.
-- Conserva tb_lote_estatus_hist para no perder el historial; si no se necesita: DROP TABLE tb_lote_estatus_hist;
SET NAMES utf8mb3;

SET @n := (SELECT COUNT(*) FROM tb_lote WHERE F_IdEstatus IN (20, 21, 22))
        + (SELECT COUNT(*) FROM tb_compratemp WHERE F_IdEstatus IN (20, 21, 22));
SET @sql := IF(@n > 0,
  'SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''Hay lotes en RECHAZADO, DEVOLUCION o RETIRO; cambie su estado antes de la reversa.''',
  'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

DROP TRIGGER IF EXISTS lote_hereda_estado;
DELETE FROM tb_estatus_lote WHERE F_IdEstatus IN (20, 21, 22);
ALTER TABLE tb_estatus_lote DROP COLUMN IF EXISTS F_Surtible;
