-- Estatus de las ubicaciones (30/11/2026): tb_ubica.Estatus queda ligado al catálogo tb_ubicasts (Id_Sts_ubica,
-- Desc_Sts: 0 SUSPENDIDO, 1 NORMAL, 2 RECIBO, ... 16 CUARENTENA, 21 REDFRIA ...). Repetible.
-- Reversa: ubica_estatus_reversa.sql. Las ubicaciones nuevas sin estatus quedan en 1 NORMAL.

-- Antes de la llave: estatus que no existan en el catálogo pasan a 1 NORMAL (en MDF no hay ninguno).
SELECT COUNT(*) AS ubicaciones_con_estatus_fuera_del_catalogo
  FROM tb_ubica u LEFT JOIN tb_ubicasts s ON s.Id_Sts_ubica = u.Estatus
 WHERE u.Estatus IS NOT NULL AND s.Id_Sts_ubica IS NULL;
UPDATE tb_ubica u LEFT JOIN tb_ubicasts s ON s.Id_Sts_ubica = u.Estatus
   SET u.Estatus = 1
 WHERE u.Estatus IS NOT NULL AND s.Id_Sts_ubica IS NULL;
UPDATE tb_ubica SET Estatus = 1 WHERE Estatus IS NULL;

ALTER TABLE tb_ubica
  MODIFY COLUMN Estatus INT(11) NOT NULL DEFAULT 1 COMMENT 'tb_ubicasts.Id_Sts_ubica',
  ADD INDEX IF NOT EXISTS idx_ubica_estatus (Estatus);

SET @fk := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
             WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_ubica' AND CONSTRAINT_NAME = 'fk_ubica_estatus');
SET @sql := IF(@fk = 0, 'ALTER TABLE tb_ubica ADD CONSTRAINT fk_ubica_estatus FOREIGN KEY (Estatus) REFERENCES tb_ubicasts (Id_Sts_ubica) ON UPDATE CASCADE ON DELETE RESTRICT', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Comprobación: ubicaciones por estatus
SELECT s.Id_Sts_ubica, s.Desc_Sts, COUNT(u.F_ClaUbi) AS ubicaciones
  FROM tb_ubicasts s LEFT JOIN tb_ubica u ON u.Estatus = s.Id_Sts_ubica
 GROUP BY s.Id_Sts_ubica ORDER BY s.Id_Sts_ubica;
