-- Usuarios de Almacén y de Compras en una sola tabla: tb_usuarios (30/11/2026). MariaDB 10.3 o superior.
-- Reversa: usuarios_unificar_reversa.sql. Correr junto con el WAR que ya usa tb_usuarios, con el sistema detenido:
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < usuarios_unificar.sql
--
-- * Una fila por usuario y acceso: F_Acceso = 'ALMACEN' (Almacén y Auditoría) o 'COMPRAS'. Cada quien conserva su
--   contraseña, PIN y perfil en cada acceso; el mismo nombre de usuario puede estar en los dos (llave única F_Usu + F_Acceso).
-- * Los de Almacén conservan su F_IdUsu. Los de Compras reciben un id nuevo (sus ids 1..n chocaban con los de Almacén);
--   la equivalencia queda en tb_usuarios_migracion y se aplica a tb_pedido_sialss.F_IdUsu (órdenes de compra) y a
--   tb_menu_usuario (permisos por usuario de opciones de Compras).
-- * Estatus (catálogo tb_estatus_usuario, F_Status): A ACTIVO, S SUSPENDIDO, B BAJA, V VACACIONES, R REVISIÓN.
--   Solo ACTIVO entra al sistema. Las altas nuevas quedan en A (ACTIVO).
-- * Todas las llaves foráneas que apuntaban a tb_usuario (tb_movinv, tb_compra, tb_compratemp… F_User → F_Usu) se pasan a
--   tb_usuarios con el mismo nombre. F_Usu ya no es único (puede estar en Almacén y en Compras): basta con que exista.
-- * tb_usuario y tb_usuariocompra quedan renombradas como respaldo (tb_usuario_respaldo_20261130 y
--   tb_usuariocompra_respaldo_20261130). Borrarlas cuando la versión nueva esté confirmada (la reversa las necesita).
-- * Todo va en un bloque: si algo falla se detiene. Antes de tocar llaves o renombrar revisa que cada usuario de Compras
--   tenga su id nuevo. Si tb_usuarios ya existe, no hace nada.

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_estatus_usuario (
  F_Status      VARCHAR(2)  NOT NULL,
  F_Descripcion VARCHAR(20) NOT NULL,
  F_Entra       TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '1 = puede iniciar sesión',
  PRIMARY KEY (F_Status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci COMMENT='Estatus de los usuarios';
INSERT INTO tb_estatus_usuario (F_Status, F_Descripcion, F_Entra) VALUES
  ('A', 'ACTIVO', 1), ('S', 'SUSPENDIDO', 0), ('B', 'BAJA', 0), ('V', 'VACACIONES', 0), ('R', 'REVISIÓN', 0)
ON DUPLICATE KEY UPDATE F_Descripcion = VALUES(F_Descripcion), F_Entra = VALUES(F_Entra);

DELIMITER $$
BEGIN NOT ATOMIC
  IF EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuarios') THEN
    SELECT 'tb_usuarios ya existe: no se hizo nada' AS aviso;
  ELSE
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuario' AND TABLE_TYPE = 'BASE TABLE')
       OR NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuariocompra' AND TABLE_TYPE = 'BASE TABLE') THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Faltan tb_usuario o tb_usuariocompra: no se hizo nada';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS
                WHERE CONSTRAINT_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME = 'tb_usuariocompra') THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hay llaves foráneas hacia tb_usuariocompra: revisarlas antes (no se hizo nada)';
    END IF;

    CREATE TABLE tb_usuarios (
      F_IdUsu     INT(11)      NOT NULL AUTO_INCREMENT,
      F_Acceso    ENUM('ALMACEN','COMPRAS') NOT NULL DEFAULT 'ALMACEN' COMMENT 'ALMACEN (también Auditoría) o COMPRAS',
      F_Usu       VARCHAR(60)  NOT NULL,
      F_Pass      VARCHAR(100) NOT NULL,
      F_Nombre    VARCHAR(100) NOT NULL,
      F_Apellido  VARCHAR(255) NOT NULL,
      F_ApellidoM VARCHAR(100) NOT NULL DEFAULT '',
      F_Status    VARCHAR(2)   NOT NULL DEFAULT 'A' COMMENT 'tb_estatus_usuario',
      F_TipUsu    INT(11)      NOT NULL,
      F_Juris     VARCHAR(255) NOT NULL DEFAULT '',
      F_Correo    VARCHAR(100) NOT NULL DEFAULT '',
      F_Area      INT(2)       NULL COMMENT 'tb_area (solo Almacén)',
      F_Proyecto  VARCHAR(50)  NOT NULL DEFAULT '',
      F_FecMod    DATE         NULL,
      F_Pin       VARCHAR(120) NULL COMMENT 'PIN cifrado (pbkdf2$iteraciones$sal$hash); NULL = sin PIN',
      F_PinFecha  DATETIME     NULL,
      PRIMARY KEY (F_IdUsu),
      UNIQUE KEY uk_usuarios_usu_acceso (F_Usu, F_Acceso),
      KEY idx_usuarios_tipusu (F_TipUsu),
      KEY idx_usuarios_area (F_Area),
      KEY idx_usuarios_status (F_Status),
      CONSTRAINT fk_usuarios_tipusu FOREIGN KEY (F_TipUsu) REFERENCES tb_tipusuario (F_IdTipo),
      CONSTRAINT fk_usuarios_area   FOREIGN KEY (F_Area) REFERENCES tb_area (F_IdArea),
      CONSTRAINT fk_usuarios_status FOREIGN KEY (F_Status) REFERENCES tb_estatus_usuario (F_Status) ON UPDATE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci COMMENT='Usuarios de Almacén y Compras';

    CREATE TABLE IF NOT EXISTS tb_usuarios_migracion (
      F_Acceso     VARCHAR(10) NOT NULL,
      F_IdAnterior INT(11)     NOT NULL,
      F_IdNuevo    INT(11)     NOT NULL,
      PRIMARY KEY (F_Acceso, F_IdAnterior)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci COMMENT='Id anterior → id en tb_usuarios';

    -- Almacén: mismo id.
    INSERT INTO tb_usuarios (F_IdUsu, F_Acceso, F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu,
                             F_Juris, F_Correo, F_Area, F_Proyecto, F_FecMod, F_Pin, F_PinFecha)
      SELECT F_IdUsu, 'ALMACEN', F_Usu, IFNULL(F_Pass, ''), F_Nombre, F_Apellido, F_ApellidoM,
             IF(F_Status IN ('A','S','B','V','R'), F_Status, 'S'), F_TipUsu, F_Juris, F_Correo, F_Area, F_Proyecto,
             F_FecMod, F_Pin, F_PinFecha
        FROM tb_usuario ORDER BY F_IdUsu;
    INSERT INTO tb_usuarios_migracion (F_Acceso, F_IdAnterior, F_IdNuevo) SELECT 'ALMACEN', F_IdUsu, F_IdUsu FROM tb_usuario;

    -- Compras: id nuevo, en el mismo orden. Se anota el id anterior de cada uno (uno por uno, por id).
    FOR c IN (SELECT F_IdUsu FROM tb_usuariocompra ORDER BY F_IdUsu) DO
      INSERT INTO tb_usuarios (F_Acceso, F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu,
                               F_Juris, F_Correo, F_Area, F_Proyecto, F_FecMod, F_Pin, F_PinFecha)
        SELECT 'COMPRAS', CONVERT(F_Usu USING utf8mb3), IFNULL(F_Pass, ''), CONVERT(F_Nombre USING utf8mb3),
               CONVERT(F_Apellido USING utf8mb3), CONVERT(F_ApellidoM USING utf8mb3),
               IF(F_Status IN ('A','S','B','V','R'), F_Status, 'S'), F_TipUsu, '', CONVERT(F_Correo USING utf8mb3), NULL,
               CONVERT(F_Proyecto USING utf8mb3), F_FecMod, F_Pin, F_PinFecha
          FROM tb_usuariocompra WHERE F_IdUsu = c.F_IdUsu;
      INSERT INTO tb_usuarios_migracion (F_Acceso, F_IdAnterior, F_IdNuevo) VALUES ('COMPRAS', c.F_IdUsu, LAST_INSERT_ID());
    END FOR;

    IF (SELECT COUNT(*) FROM tb_usuarios_migracion WHERE F_Acceso = 'COMPRAS') <> (SELECT COUNT(*) FROM tb_usuariocompra)
       OR (SELECT COUNT(*) FROM tb_usuarios WHERE F_Acceso = 'ALMACEN') <> (SELECT COUNT(*) FROM tb_usuario) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No se copiaron todos los usuarios: revisar tb_usuarios (las tablas anteriores no se tocaron)';
    END IF;

    -- Órdenes de compra y permisos por usuario de Compras: al id nuevo.
    UPDATE tb_pedido_sialss p JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdAnterior = p.F_IdUsu
       SET p.F_IdUsu = m.F_IdNuevo;
    IF EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_menu_usuario') THEN
      UPDATE tb_menu_usuario mu
        JOIN tb_menu_opcion o ON o.F_IdOpcion = mu.F_IdOpcion AND o.F_Acceso = 'COMPRAS'
        JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdAnterior = mu.F_IdUsu
         SET mu.F_IdUsu = m.F_IdNuevo;
    END IF;

    -- Llaves foráneas hacia tb_usuario: se anotan, se quitan, se renombran las tablas y se vuelven a crear hacia tb_usuarios.
    CREATE TEMPORARY TABLE llaves_usuario AS
      SELECT k.TABLE_NAME AS tabla, k.CONSTRAINT_NAME AS llave,
             GROUP_CONCAT(CONCAT('`', k.COLUMN_NAME, '`') ORDER BY k.ORDINAL_POSITION) AS columnas,
             GROUP_CONCAT(CONCAT('`', k.REFERENCED_COLUMN_NAME, '`') ORDER BY k.ORDINAL_POSITION) AS referidas
        FROM information_schema.KEY_COLUMN_USAGE k
       WHERE k.TABLE_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_NAME = 'tb_usuario'
       GROUP BY k.TABLE_NAME, k.CONSTRAINT_NAME;
    FOR r IN (SELECT tabla, llave FROM llaves_usuario) DO
      EXECUTE IMMEDIATE CONCAT('ALTER TABLE `', r.tabla, '` DROP FOREIGN KEY `', r.llave, '`');
    END FOR;

    RENAME TABLE tb_usuario TO tb_usuario_respaldo_20261130, tb_usuariocompra TO tb_usuariocompra_respaldo_20261130;

    FOR r IN (SELECT tabla, llave, columnas, referidas FROM llaves_usuario) DO
      EXECUTE IMMEDIATE CONCAT('ALTER TABLE `', r.tabla, '` ADD CONSTRAINT `', r.llave, '` FOREIGN KEY (', r.columnas,
                               ') REFERENCES tb_usuarios (', r.referidas, ')');
    END FOR;
    SELECT CONCAT('Llaves pasadas a tb_usuarios: ', (SELECT COUNT(*) FROM llaves_usuario)) AS aviso;
    DROP TEMPORARY TABLE llaves_usuario;
  END IF;
END$$
DELIMITER ;

-- Comprobación
SELECT u.F_Acceso, e.F_Descripcion AS estatus, COUNT(*) AS usuarios
  FROM tb_usuarios u JOIN tb_estatus_usuario e ON e.F_Status = u.F_Status
 GROUP BY u.F_Acceso, e.F_Descripcion ORDER BY u.F_Acceso, e.F_Descripcion;
SELECT F_IdAnterior AS id_compras_anterior, F_IdNuevo AS id_nuevo FROM tb_usuarios_migracion WHERE F_Acceso = 'COMPRAS' ORDER BY F_IdAnterior;
