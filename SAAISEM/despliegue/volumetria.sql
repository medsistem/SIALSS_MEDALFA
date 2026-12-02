-- Volumetría opcional en la entrada manual y automática (01/12/2026). La tabla volumetria ya existía (vacía) pero no
-- tenía las medidas de la tarima que el código leía y escribía. Agrega altoTarima, anchoTarima, largoTarima y
-- unidadVolTarima, e índices por clave y lote y por F_IdVolumetria en la compra. Repetible.
-- Reversa: volumetria_reversa.sql.
SET NAMES utf8mb4;

ALTER TABLE volumetria
  ADD COLUMN IF NOT EXISTS altoTarima DOUBLE DEFAULT NULL AFTER unidadVolConcentrada,
  ADD COLUMN IF NOT EXISTS anchoTarima DOUBLE DEFAULT NULL AFTER altoTarima,
  ADD COLUMN IF NOT EXISTS largoTarima DOUBLE DEFAULT NULL AFTER anchoTarima,
  ADD COLUMN IF NOT EXISTS unidadVolTarima VARCHAR(15) DEFAULT NULL AFTER largoTarima,
  ADD INDEX IF NOT EXISTS idx_volumetria_clave_lote (claPro, claLot);

ALTER TABLE tb_compratemp ADD INDEX IF NOT EXISTS idx_compratemp_volumetria (F_IdVolumetria);

SELECT COUNT(*) AS volumetrias FROM volumetria;
