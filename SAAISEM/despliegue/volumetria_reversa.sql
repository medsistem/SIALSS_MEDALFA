-- Reversa de volumetria.sql: quita las medidas de la tarima y los índices (se pierden las medidas de tarima capturadas).
ALTER TABLE tb_compratemp DROP INDEX IF EXISTS idx_compratemp_volumetria;
ALTER TABLE volumetria
  DROP INDEX IF EXISTS idx_volumetria_clave_lote,
  DROP COLUMN IF EXISTS unidadVolTarima,
  DROP COLUMN IF EXISTS largoTarima,
  DROP COLUMN IF EXISTS anchoTarima,
  DROP COLUMN IF EXISTS altoTarima;
