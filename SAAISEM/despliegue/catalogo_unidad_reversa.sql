-- Reversa de catalogo_unidad.sql: tb_medicaunidad vuelve a su forma anterior (llave con fecha y tipo, sin valores por
-- defecto, sin llave a tb_uniatn ni columnas F_Usuario / F_FecAlta). Las asignaciones se conservan.
SET NAMES utf8mb4;

DELIMITER $$
BEGIN NOT ATOMIC
  IF EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE()
              AND TABLE_NAME = 'tb_medicaunidad' AND CONSTRAINT_NAME = 'fk_medicaunidad_unidad') THEN
    ALTER TABLE tb_medicaunidad DROP FOREIGN KEY fk_medicaunidad_unidad;
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'tb_medicaunidad' AND COLUMN_NAME = 'F_Usuario') THEN
    ALTER TABLE tb_medicaunidad
      DROP PRIMARY KEY,
      ADD PRIMARY KEY (F_ClaUni, F_ClaPro, F_FecActualizada, F_Tipo),
      DROP COLUMN F_Usuario,
      DROP COLUMN F_FecAlta,
      MODIFY F_Autorizado INT(2) NOT NULL,
      MODIFY F_CantMax INT(11) NOT NULL,
      MODIFY F_Tipo VARCHAR(100) NOT NULL,
      MODIFY F_FecActualizada DATE NOT NULL,
      MODIFY F_Cause VARCHAR(20) NOT NULL,
      MODIFY F_AutorizaSalud INT(2) NOT NULL;
  END IF;
END$$
DELIMITER ;
