-- Unifica el catálogo de modelos en tb_modelo (01/12/2026). MariaDB 10.3 o superior.
-- Reversa: modelo_unificar_reversa.sql. Correr con un usuario con permiso ALTER, CREATE TEMPORARY TABLES y DROP:
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < modelo_unificar.sql
--
-- * La tabla `modelo` es una copia del catálogo de SALPE (marca_id y categoria_id de SALPE) que ninguna aplicación lee
--   en sialss_mdf: SIALSS (Entrada y Carga de Equipos) y SALPE (kardex de almacén) leen tb_modelo.
-- * tb_modelo recibe F_ClaMar (tb_marca), F_Categoria (nombre de la categoría), F_Descripcion, F_Activo y
--   F_IdModeloSalpe (id que tenía en `modelo`, para rastrear y para la reversa).
-- * Cada modelo pasa con su marca de SIALSS (tb_marca, por nombre sin acentos ni mayúsculas). SAXON, SMARTBITT y
--   TRIPP LITE son SAXXON, SMARTBIT y TRIPP-LITE; UBIQUITI se da de alta en tb_marca si no existe.
-- * Los 'S/M' no pasan: ya existe 100 SIN MODELO. Un modelo con el mismo nombre y la misma marca no se repite.
-- * Al final se borra `modelo`. Respaldo antes de correrlo:
--     mariadb-dump --single-transaction sialss_mdf modelo tb_modelo tb_marca categoria > respaldo_modelo.sql
-- * Si `modelo` no existe, solo agrega las columnas. Si algo falla se detiene sin borrar `modelo`.

SET NAMES utf8mb4;

ALTER TABLE tb_modelo
  ADD COLUMN IF NOT EXISTS F_ClaMar        INT(11)      NULL COMMENT 'Marca del modelo (tb_marca.F_ClaMar)' AFTER F_DesModelo,
  ADD COLUMN IF NOT EXISTS F_Categoria     VARCHAR(100) NULL COMMENT 'Categoría del equipo' AFTER F_ClaMar,
  ADD COLUMN IF NOT EXISTS F_Descripcion   VARCHAR(250) NULL AFTER F_Categoria,
  ADD COLUMN IF NOT EXISTS F_Activo        TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 = se ofrece en las pantallas' AFTER F_Descripcion,
  ADD COLUMN IF NOT EXISTS F_IdModeloSalpe BIGINT(20)   NULL COMMENT 'id que tenía en la tabla modelo (SALPE)' AFTER F_Activo,
  ADD INDEX IF NOT EXISTS ix_modelo_marca (F_ClaMar),
  ADD INDEX IF NOT EXISTS ix_modelo_salpe (F_IdModeloSalpe);

DELIMITER $$
BEGIN NOT ATOMIC
  DECLARE faltan INT DEFAULT 0;
  IF NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'modelo' AND TABLE_TYPE = 'BASE TABLE') THEN
    SELECT 'La tabla modelo no existe: solo se agregaron las columnas de tb_modelo' AS aviso;
  ELSE
    CREATE TEMPORARY TABLE tmp_marca_salpe (
      id BIGINT PRIMARY KEY, nombre VARCHAR(80), nombre_sialss VARCHAR(80), F_ClaMar INT NULL
    ) DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;
    INSERT INTO tmp_marca_salpe (id, nombre, nombre_sialss) VALUES
  (1, 'Dell', 'DELL'),
  (2, 'HP', 'HP'),
  (3, 'Lenovo', 'LENOVO'),
  (4, 'Apple', 'APPLE'),
  (5, 'Samsung', 'SAMSUNG'),
  (6, 'Epson', 'EPSON'),
  (7, 'Zebra', 'ZEBRA'),
  (8, 'Cisco', 'CISCO'),
  (9, 'Ubiquiti', 'UBIQUITI'),
  (11, 'TP-Link', 'TP-LINK'),
  (13, 'APC', 'APC'),
  (139, '3NSTAR', '3NSTAR'),
  (140, 'ACER', 'ACER'),
  (141, 'ALCATEL', 'ALCATEL'),
  (142, 'AOC', 'AOC'),
  (143, 'ARMADA', 'ARMADA'),
  (144, 'ASUS', 'ASUS'),
  (145, 'AVTECH', 'AVTECH'),
  (146, 'BROTHER', 'BROTHER'),
  (147, 'CDP', 'CDP'),
  (148, 'CNB', 'CNB'),
  (149, 'COMPAQ', 'COMPAQ'),
  (150, 'COMPLET', 'COMPLET'),
  (151, 'CYBERPOWER', 'CYBERPOWER'),
  (152, 'DAHUA', 'DAHUA'),
  (153, 'ECLINE', 'ECLINE'),
  (154, 'ENSAMBLADA', 'ENSAMBLADA'),
  (155, 'EPCOM', 'EPCOM'),
  (156, 'FORZA', 'FORZA'),
  (157, 'GHIA', 'GHIA'),
  (158, 'HDCVI', 'HDCVI'),
  (159, 'HIKVISION', 'HIKVISION'),
  (160, 'HISENSE', 'HISENSE'),
  (161, 'HONEYWELL', 'HONEYWELL'),
  (162, 'HUAWEI', 'HUAWEI'),
  (163, 'IRIS', 'IRIS'),
  (164, 'ISB', 'ISB'),
  (165, 'JVC', 'JVC'),
  (166, 'KINGSTON', 'KINGSTON'),
  (167, 'KMEX', 'KMEX'),
  (168, 'LG', 'LG'),
  (169, 'LINX', 'LINX'),
  (170, 'MOTOROLA', 'MOTOROLA'),
  (171, 'NEWLAND', 'NEWLAND'),
  (172, 'NOKIA', 'NOKIA'),
  (173, 'OPTICON', 'OPTICON'),
  (174, 'OXIGO', 'OXIGO'),
  (175, 'PANASONIC', 'PANASONIC'),
  (176, 'PHILIPS', 'PHILIPS'),
  (177, 'POLYCOM', 'POLYCOM'),
  (178, 'PROTEHUS', 'PROTEHUS'),
  (179, 'PSH', 'PSH'),
  (180, 'QUARONI', 'QUARONI'),
  (181, 'RC2', 'RC2'),
  (182, 'SANGOMA', 'SANGOMA'),
  (183, 'SAXON', 'SAXXON'),
  (184, 'SELECT SOUND', 'SELECT SOUND'),
  (185, 'SERCOM', 'SERCOM'),
  (186, 'SIN MARCA', 'SIN MARCA'),
  (187, 'SMARTBITT', 'SMARTBIT'),
  (188, 'STEREN', 'STEREN'),
  (189, 'SYMBOL', 'SYMBOL'),
  (190, 'SYNOLOGY', 'SYNOLOGY'),
  (191, 'TELMEX', 'TELMEX'),
  (192, 'TITANIUM', 'TITANIUM'),
  (193, 'TRENDNET', 'TRENDNET'),
  (194, 'TRIPP LITE', 'TRIPP-LITE'),
  (195, 'VORAGO', 'VORAGO'),
  (196, 'VTECH', 'VTECH'),
  (197, 'WATCHGUARD', 'WATCHGUARD'),
  (198, 'XEROX', 'XEROX'),
  (199, 'ZTE', 'ZTE');

    INSERT INTO tb_marca (F_DesMar)
      SELECT DISTINCT t.nombre_sialss FROM tmp_marca_salpe t
       WHERE t.nombre_sialss = 'UBIQUITI'
         AND NOT EXISTS (SELECT 1 FROM tb_marca ma WHERE UPPER(TRIM(ma.F_DesMar)) = t.nombre_sialss);
    UPDATE tmp_marca_salpe t
       SET t.F_ClaMar = (SELECT MIN(ma.F_ClaMar) FROM tb_marca ma WHERE UPPER(TRIM(ma.F_DesMar)) = t.nombre_sialss);

    SELECT COUNT(*) INTO faltan FROM modelo m LEFT JOIN tmp_marca_salpe t ON t.id = m.marca_id
     WHERE t.F_ClaMar IS NULL;
    IF faltan > 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hay modelos con una marca sin equivalente en tb_marca: no se pasó nada';
    END IF;

    INSERT INTO tb_modelo (F_DesModelo, F_ClaMar, F_Categoria, F_Descripcion, F_Activo, F_IdModeloSalpe)
      SELECT UPPER(TRIM(m.nombre)), t.F_ClaMar, c.nombre, m.descripcion, m.activo, m.id
        FROM modelo m
        JOIN tmp_marca_salpe t ON t.id = m.marca_id
        LEFT JOIN categoria c ON c.id = m.categoria_id
       WHERE UPPER(TRIM(m.nombre)) NOT IN ('S/M', 'SIN MODELO', '')
         AND NOT EXISTS (SELECT 1 FROM tb_modelo x WHERE x.F_IdModeloSalpe = m.id)
         AND NOT EXISTS (SELECT 1 FROM tb_modelo x WHERE x.F_DesModelo = CONVERT(UPPER(TRIM(m.nombre)) USING utf8mb3) COLLATE utf8mb3_general_ci
                                                     AND x.F_ClaMar = t.F_ClaMar)
       ORDER BY m.id;

    SELECT COUNT(*) INTO faltan FROM modelo m JOIN tmp_marca_salpe t ON t.id = m.marca_id
     WHERE UPPER(TRIM(m.nombre)) NOT IN ('S/M', 'SIN MODELO', '')
       AND NOT EXISTS (SELECT 1 FROM tb_modelo x WHERE x.F_DesModelo = CONVERT(UPPER(TRIM(m.nombre)) USING utf8mb3) COLLATE utf8mb3_general_ci
                                                   AND x.F_ClaMar = t.F_ClaMar);
    IF faltan > 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No pasaron todos los modelos: modelo no se borró';
    END IF;

    DROP TEMPORARY TABLE tmp_marca_salpe;
    DROP TABLE modelo;
    SELECT 'Modelos unificados en tb_modelo; la tabla modelo se borró' AS resultado,
           (SELECT COUNT(*) FROM tb_modelo) AS modelos,
           (SELECT COUNT(*) FROM tb_modelo WHERE F_IdModeloSalpe IS NOT NULL) AS de_salpe;
  END IF;
END $$
DELIMITER ;
