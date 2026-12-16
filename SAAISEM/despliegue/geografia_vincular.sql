-- Vincula región, estado, municipio y jurisdicción con llaves foráneas (01/12/2026). MariaDB 10.3 o superior.
-- Reversa: geografia_vincular_reversa.sql. Correr con un usuario con permiso ALTER y REFERENCES:
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < geografia_vincular.sql
-- Respaldo antes de correrlo:
--     mariadb-dump --single-transaction sialss_mdf tb_region tb_estado tb_municipio tb_juriis tb_muniis > respaldo_geografia.sql
--
--   tb_region (8)  <-  tb_estado.F_ClaRegion (32)  <-  tb_municipio.F_ClaEdo (2442, catálogo INEGI)
--                                                  <-  tb_juriis.F_Estado   (jurisdicciones)
--                                                  <-  tb_muniis.F_Estado   (municipios de las unidades)
--   tb_juriis      <-  tb_municipio.F_JurMunIS (jurisdicción del municipio; NULL = sin jurisdicción)
--   tb_municipio   <-  tb_muniis.F_IdMuni      (municipio INEGI de cada municipio de unidades; NULL = sin equivalente)
--   (ya existían: tb_muniis.F_JurMunIS -> tb_juriis, tb_uniatn.F_ClaJur -> tb_juriis, tb_uniatn.F_ClaMun -> tb_muniis)
--
-- * Datos que se corrigen antes de crear las llaves:
--   - tb_municipio.F_ClaEdo con espacio al final ('05 ', '06 ', '07 '): se recorta.
--   - LERMA tenía estado 05 (Coahuila) en tb_juriis y tb_muniis: Lerma es del Estado de México (15).
--   - tb_municipio.F_JurMunIS estaba vacía y era parte de la llave primaria: la llave queda solo en F_IdMuni,
--     la columna acepta NULL y se llena con la jurisdicción de los municipios que la tienen en tb_muniis.
-- * tb_muniis.F_IdMuni se llena por nombre y estado (sin acentos ni mayúsculas). SANTA MARIA TEPEPAN es un pueblo de
--   Xochimilco: queda con el municipio XOCHIMILCO. MUNIS (genérico) queda sin municipio.
-- * Si hay algún dato huérfano se detiene antes de crear las llaves. Se puede volver a correr.

SET NAMES utf8mb4;

UPDATE tb_municipio SET F_ClaEdo = TRIM(F_ClaEdo), F_ClaMuni = TRIM(F_ClaMuni)
 WHERE CHAR_LENGTH(F_ClaEdo) <> CHAR_LENGTH(TRIM(F_ClaEdo)) OR CHAR_LENGTH(F_ClaMuni) <> CHAR_LENGTH(TRIM(F_ClaMuni));
UPDATE tb_juriis SET F_Estado = '15' WHERE UPPER(TRIM(F_DesJurIS)) = 'LERMA' AND F_Estado = '05';
UPDATE tb_muniis SET F_Estado = '15' WHERE UPPER(TRIM(F_DesMunIS)) = 'LERMA' AND F_Estado = '05';

-- Estados sin región válida (en el respaldo del 30/11/2026 eran 19 con 0): se llenan con el catálogo de 8 regiones.
-- Los que ya tienen una región de tb_region no se tocan.
UPDATE tb_estado e LEFT JOIN tb_region r ON r.F_ClaRegion = e.F_ClaRegion
   SET e.F_ClaRegion = CASE
       WHEN e.F_ClaEdo IN ('02','03','10','25','26')      THEN 1
       WHEN e.F_ClaEdo IN ('05','08','19','28')           THEN 2
       WHEN e.F_ClaEdo IN ('06','14','16','18')           THEN 3
       WHEN e.F_ClaEdo IN ('21','29','30')                THEN 4
       WHEN e.F_ClaEdo IN ('01','11','22','24','32')      THEN 5
       WHEN e.F_ClaEdo IN ('09','13','15','17')           THEN 6
       WHEN e.F_ClaEdo IN ('12','20')                     THEN 7
       WHEN e.F_ClaEdo IN ('04','07','23','27','31')      THEN 8
       ELSE e.F_ClaRegion END
 WHERE r.F_ClaRegion IS NULL;

-- Hay bases donde tb_municipio no trae F_JurMunIS (respaldo del 30/11/2026): se agrega para que este script y el de regiones corran.
ALTER TABLE tb_municipio ADD COLUMN IF NOT EXISTS F_JurMunIS VARCHAR(15) NULL COMMENT 'Jurisdicción del municipio (tb_juriis.F_ClaJurIS)';

-- tb_municipio: llave solo en F_IdMuni y F_JurMunIS opcional.
DELIMITER $$
BEGIN NOT ATOMIC
  IF (SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'tb_municipio' AND CONSTRAINT_NAME = 'PRIMARY') > 1 THEN
    ALTER TABLE tb_municipio DROP PRIMARY KEY, ADD PRIMARY KEY (F_IdMuni),
      MODIFY F_JurMunIS VARCHAR(15) NULL COMMENT 'Jurisdicción del municipio (tb_juriis.F_ClaJurIS)';
  END IF;
END $$
DELIMITER ;
UPDATE tb_municipio SET F_JurMunIS = NULL WHERE TRIM(F_JurMunIS) = '';

ALTER TABLE tb_muniis
  ADD COLUMN IF NOT EXISTS F_IdMuni INT(4) NULL COMMENT 'Municipio del catálogo INEGI (tb_municipio.F_IdMuni)' AFTER F_Estado;

-- Municipio INEGI de cada municipio de unidades: mismo estado y mismo nombre (utf8mb3_general_ci no distingue acentos).
UPDATE tb_muniis mi
  JOIN tb_municipio m ON m.F_ClaEdo = mi.F_Estado AND UPPER(TRIM(m.F_DesMucipio)) = UPPER(TRIM(mi.F_DesMunIS))
   SET mi.F_IdMuni = m.F_IdMuni
 WHERE mi.F_IdMuni IS NULL;
UPDATE tb_muniis mi
  JOIN tb_municipio m ON m.F_ClaEdo = '09' AND UPPER(m.F_DesMucipio) = 'XOCHIMILCO'
   SET mi.F_IdMuni = m.F_IdMuni
 WHERE mi.F_IdMuni IS NULL AND UPPER(TRIM(mi.F_DesMunIS)) = 'SANTA MARIA TEPEPAN' AND mi.F_Estado = '09';

-- Jurisdicción del municipio INEGI, tomada de tb_muniis (si un municipio está en dos jurisdicciones, la menor).
UPDATE tb_municipio m
  JOIN (SELECT F_IdMuni, MIN(F_JurMunIS) AS jur FROM tb_muniis WHERE F_IdMuni IS NOT NULL GROUP BY F_IdMuni) x
    ON x.F_IdMuni = m.F_IdMuni
   SET m.F_JurMunIS = x.jur
 WHERE m.F_JurMunIS IS NULL;

DELIMITER $$
BEGIN NOT ATOMIC
  DECLARE huerfanos INT DEFAULT 0;
  SELECT (SELECT COUNT(*) FROM tb_estado e WHERE NOT EXISTS (SELECT 1 FROM tb_region r WHERE r.F_ClaRegion = e.F_ClaRegion))
       + (SELECT COUNT(*) FROM tb_municipio m WHERE NOT EXISTS (SELECT 1 FROM tb_estado e WHERE e.F_ClaEdo = m.F_ClaEdo))
       + (SELECT COUNT(*) FROM tb_municipio m WHERE m.F_JurMunIS IS NOT NULL
                 AND NOT EXISTS (SELECT 1 FROM tb_juriis j WHERE j.F_ClaJurIS = m.F_JurMunIS))
       + (SELECT COUNT(*) FROM tb_juriis j WHERE j.F_Estado IS NOT NULL
                 AND NOT EXISTS (SELECT 1 FROM tb_estado e WHERE e.F_ClaEdo = j.F_Estado))
       + (SELECT COUNT(*) FROM tb_muniis mi WHERE mi.F_Estado IS NOT NULL
                 AND NOT EXISTS (SELECT 1 FROM tb_estado e WHERE e.F_ClaEdo = mi.F_Estado))
    INTO huerfanos;
  IF huerfanos > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hay datos sin su región, estado o jurisdicción: no se crearon las llaves';
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_estado_region') THEN
    ALTER TABLE tb_estado ADD CONSTRAINT fk_estado_region FOREIGN KEY (F_ClaRegion) REFERENCES tb_region (F_ClaRegion) ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_municipio_estado') THEN
    ALTER TABLE tb_municipio ADD CONSTRAINT fk_municipio_estado FOREIGN KEY (F_ClaEdo) REFERENCES tb_estado (F_ClaEdo) ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_municipio_juris') THEN
    ALTER TABLE tb_municipio ADD CONSTRAINT fk_municipio_juris FOREIGN KEY (F_JurMunIS) REFERENCES tb_juriis (F_ClaJurIS) ON UPDATE CASCADE ON DELETE SET NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_juriis_estado') THEN
    ALTER TABLE tb_juriis ADD CONSTRAINT fk_juriis_estado FOREIGN KEY (F_Estado) REFERENCES tb_estado (F_ClaEdo) ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_muniis_estado') THEN
    ALTER TABLE tb_muniis ADD CONSTRAINT fk_muniis_estado FOREIGN KEY (F_Estado) REFERENCES tb_estado (F_ClaEdo) ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'fk_muniis_municipio') THEN
    ALTER TABLE tb_muniis ADD CONSTRAINT fk_muniis_municipio FOREIGN KEY (F_IdMuni) REFERENCES tb_municipio (F_IdMuni) ON UPDATE CASCADE ON DELETE SET NULL;
  END IF;

  SELECT 'Región, estado, municipio y jurisdicción vinculados' AS resultado,
         (SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE()
           AND CONSTRAINT_NAME IN ('fk_estado_region','fk_municipio_estado','fk_municipio_juris','fk_juriis_estado',
                                   'fk_muniis_estado','fk_muniis_municipio')) AS llaves_nuevas,
         (SELECT COUNT(*) FROM tb_muniis WHERE F_IdMuni IS NOT NULL) AS muniis_con_municipio,
         (SELECT COUNT(*) FROM tb_municipio WHERE F_JurMunIS IS NOT NULL) AS municipios_con_juris;
END $$
DELIMITER ;
