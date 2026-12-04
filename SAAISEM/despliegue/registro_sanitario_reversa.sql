-- Reversa de registro_sanitario.sql: quita el vínculo con las entradas y las columnas agregadas (se pierden esos datos).
-- No borra tb_registro_sanitario ni tb_registro_medicamento, que ya existían en producción.
DROP TABLE IF EXISTS tb_registro_sanitario_compra;
ALTER TABLE tb_registro_sanitario
  DROP INDEX IF EXISTS idx_regsan_numero,
  DROP COLUMN IF EXISTS F_Titular,
  DROP COLUMN IF EXISTS F_TipoMedicamento,
  DROP COLUMN IF EXISTS F_Fabricante,
  DROP COLUMN IF EXISTS F_Complemento,
  DROP COLUMN IF EXISTS F_DenGenerica,
  DROP COLUMN IF EXISTS F_DenDistintiva;
