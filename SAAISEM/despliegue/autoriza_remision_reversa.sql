-- Reversa de autoriza_remision.sql (se pierde la bitácora de autorizaciones).
ALTER TABLE tb_compra DROP INDEX IF EXISTS idx_compra_folremi;
DROP TABLE IF EXISTS tb_autoriza_remision;
