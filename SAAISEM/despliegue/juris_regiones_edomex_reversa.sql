-- Reversa de juris_regiones_edomex.sql (01/12/2026).
-- Quita la región de los municipios, borra las regiones R01-R20 que no use ninguna unidad ni tb_muniis y los
-- municipios agregados (Luvianos, San José del Rincón, Tonanitla) si nadie los usa. Lerma no regresa a la 3 LERMA:
-- si se necesita, UPDATE tb_municipio SET F_JurMunIS = '3' WHERE F_ClaEdo = '15' AND F_DesMucipio = 'Lerma';

START TRANSACTION;
UPDATE tb_municipio SET F_JurMunIS = NULL WHERE F_JurMunIS LIKE 'R__';
DELETE FROM tb_juriis WHERE F_ClaJurIS LIKE 'R__'
  AND F_ClaJurIS NOT IN (SELECT F_ClaJur FROM tb_uniatn WHERE F_ClaJur IS NOT NULL)
  AND F_ClaJurIS NOT IN (SELECT F_JurMunIS FROM tb_muniis);
DELETE FROM tb_municipio WHERE F_ClaEdo = '15' AND F_ClaMuni IN ('123', '124', '125')
  AND F_IdMuni NOT IN (SELECT F_IdMuni FROM tb_muniis WHERE F_IdMuni IS NOT NULL);
COMMIT;
