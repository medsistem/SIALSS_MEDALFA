-- Catálogo por unidad (01/12/2026): qué claves del catálogo general (tb_medica) tiene asignadas cada unidad (tb_uniatn).
-- Reutiliza tb_medicaunidad (estaba vacía y solo la leían medicamentoUnidad.jsp y gnrMedUnidad.jsp, fuera del menú):
--   * una fila por unidad y clave (llave F_ClaUni, F_ClaPro; antes también fecha y tipo, lo que permitía repetidos);
--   * llave a tb_uniatn (si se borra la unidad, se borra su catálogo) y la que ya tenía a tb_medica;
--   * valores por defecto en las columnas anteriores (F_Autorizado = 1, F_AutorizaSalud = 1, F_CantMax = 0 sin límite,
--     F_Tipo / F_Cause vacíos, F_FecActualizada = hoy) para que las pantallas anteriores sigan leyendo;
--   * F_Usuario y F_FecAlta: quién y cuándo la asignó.
-- Repetible. Correr con:  mysql ... sialss_mdf < catalogo_unidad.sql   (se detiene en el primer error).
-- Reversa: catalogo_unidad_reversa.sql. Después: menu_catalogo_unidad.sql si el menú sale de tablas.
SET NAMES utf8mb4;

DELIMITER $$
BEGIN NOT ATOMIC
  -- Claves de unidad que no existen: no se puede poner la llave. Se detiene sin cambiar nada.
  IF EXISTS (SELECT 1 FROM tb_medicaunidad mu LEFT JOIN tb_uniatn u ON u.F_ClaCli = mu.F_ClaUni WHERE u.F_ClaCli IS NULL) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'tb_medicaunidad tiene unidades que no están en tb_uniatn: revisarlas antes (no se hizo nada)';
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'tb_medicaunidad' AND COLUMN_NAME = 'F_Usuario') THEN
    -- Repetidos de la llave anterior (misma unidad y clave con otra fecha o tipo): se queda el más reciente.
    DELETE a FROM tb_medicaunidad a JOIN tb_medicaunidad b
        ON b.F_ClaUni = a.F_ClaUni AND b.F_ClaPro = a.F_ClaPro
       AND (b.F_FecActualizada > a.F_FecActualizada OR (b.F_FecActualizada = a.F_FecActualizada AND b.F_Tipo > a.F_Tipo));

    ALTER TABLE tb_medicaunidad
      MODIFY F_Autorizado INT(2) NOT NULL DEFAULT 1,
      MODIFY F_CantMax INT(11) NOT NULL DEFAULT 0 COMMENT '0 = sin límite',
      MODIFY F_Tipo VARCHAR(100) NOT NULL DEFAULT '',
      MODIFY F_FecActualizada DATE NOT NULL DEFAULT (CURRENT_DATE),
      MODIFY F_Cause VARCHAR(20) NOT NULL DEFAULT '',
      MODIFY F_AutorizaSalud INT(2) NOT NULL DEFAULT 1,
      ADD COLUMN F_Usuario VARCHAR(60) NULL COMMENT 'quién asignó la clave',
      ADD COLUMN F_FecAlta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      DROP PRIMARY KEY,
      ADD PRIMARY KEY (F_ClaUni, F_ClaPro);
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'tb_medicaunidad' AND CONSTRAINT_NAME = 'fk_medicaunidad_unidad') THEN
    ALTER TABLE tb_medicaunidad ADD CONSTRAINT fk_medicaunidad_unidad FOREIGN KEY (F_ClaUni)
      REFERENCES tb_uniatn (F_ClaCli) ON UPDATE CASCADE ON DELETE CASCADE;
  END IF;
END$$
DELIMITER ;

-- Comprobación
SELECT COUNT(*) AS claves_asignadas, COUNT(DISTINCT F_ClaUni) AS unidades_con_catalogo FROM tb_medicaunidad;
