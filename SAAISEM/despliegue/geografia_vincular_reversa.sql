-- Reversa de geografia_vincular.sql (01/12/2026).
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < geografia_vincular_reversa.sql
-- Quita las llaves foráneas nuevas y la columna tb_muniis.F_IdMuni, y deja tb_municipio con su llave anterior
-- (F_IdMuni, F_JurMunIS) y F_JurMunIS vacía. No regresa el estado 05 de LERMA ni los espacios de F_ClaEdo:
-- para eso cargue el respaldo tomado antes (respaldo_geografia.sql).

ALTER TABLE tb_muniis    DROP FOREIGN KEY IF EXISTS fk_muniis_municipio;
ALTER TABLE tb_muniis    DROP FOREIGN KEY IF EXISTS fk_muniis_estado;
ALTER TABLE tb_juriis    DROP FOREIGN KEY IF EXISTS fk_juriis_estado;
ALTER TABLE tb_municipio DROP FOREIGN KEY IF EXISTS fk_municipio_juris;
ALTER TABLE tb_municipio DROP FOREIGN KEY IF EXISTS fk_municipio_estado;
ALTER TABLE tb_estado    DROP FOREIGN KEY IF EXISTS fk_estado_region;

ALTER TABLE tb_muniis DROP INDEX IF EXISTS fk_muniis_municipio, DROP INDEX IF EXISTS fk_muniis_estado,
                      DROP COLUMN IF EXISTS F_IdMuni;
ALTER TABLE tb_juriis DROP INDEX IF EXISTS fk_juriis_estado;
ALTER TABLE tb_estado DROP INDEX IF EXISTS fk_estado_region;
ALTER TABLE tb_municipio DROP INDEX IF EXISTS fk_municipio_juris, DROP INDEX IF EXISTS fk_municipio_estado;

UPDATE tb_municipio SET F_JurMunIS = '' WHERE F_JurMunIS IS NULL OR F_JurMunIS <> '';
ALTER TABLE tb_municipio MODIFY F_JurMunIS VARCHAR(15) NOT NULL DEFAULT '',
  DROP PRIMARY KEY, ADD PRIMARY KEY (F_IdMuni, F_JurMunIS);
