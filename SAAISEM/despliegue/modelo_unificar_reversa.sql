-- Reversa de modelo_unificar.sql (01/12/2026).
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < modelo_unificar_reversa.sql
-- 1. Vuelve a crear la tabla `modelo` desde el respaldo tomado antes de unificar (cárguelo primero si se quiere):
--     mysql ... sialss_mdf < respaldo_modelo.sql      (trae modelo, tb_modelo, tb_marca y categoria tal como estaban)
--    Si carga ese respaldo completo, no hace falta nada más: tb_modelo y tb_marca regresan como estaban
--    (ojo: se pierden los modelos y marcas dados de alta después).
-- 2. Sin el respaldo, este script quita de tb_modelo lo que llegó de `modelo` y no se ha usado en tb_lote,
--    y quita las columnas nuevas. Las versiones del WAR anteriores no las usan.

DELETE FROM tb_modelo
 WHERE F_IdModeloSalpe IS NOT NULL
   AND F_ClaModelo NOT IN (SELECT F_Modelo FROM tb_lote WHERE F_Modelo IS NOT NULL);
SELECT COUNT(*) AS modelos_de_salpe_en_uso_que_se_quedan FROM tb_modelo WHERE F_IdModeloSalpe IS NOT NULL;

ALTER TABLE tb_modelo
  DROP INDEX IF EXISTS ix_modelo_marca,
  DROP INDEX IF EXISTS ix_modelo_salpe,
  DROP COLUMN IF EXISTS F_IdModeloSalpe,
  DROP COLUMN IF EXISTS F_Activo,
  DROP COLUMN IF EXISTS F_Descripcion,
  DROP COLUMN IF EXISTS F_Categoria,
  DROP COLUMN IF EXISTS F_ClaMar;
