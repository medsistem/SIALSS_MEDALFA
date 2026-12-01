-- Reversa de usuarios_unificar.sql: regresa a tb_usuario (Almacén) y tb_usuariocompra (Compras). MariaDB 10.3 o superior.
-- Requiere las tablas de respaldo que dejó el script (tb_usuario_respaldo_20261130 y tb_usuariocompra_respaldo_20261130)
-- y volver a desplegar el WAR anterior. Correr con el sistema detenido:
--     mysql -h <servidor> -u <usuario> -p --default-character-set=utf8mb4 sialss_mdf < usuarios_unificar_reversa.sql
-- Lo que cambió en tb_usuarios después de la migración (contraseñas, PIN, estatus, usuarios nuevos) se pasa a las tablas
-- anteriores; VACACIONES y REVISIÓN quedan como S (suspendido), porque la versión anterior solo conoce A, S y B.

SET NAMES utf8mb4;

DELIMITER $$
BEGIN NOT ATOMIC
  IF NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuarios')
     OR NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuario_respaldo_20261130')
     OR NOT EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_usuariocompra_respaldo_20261130') THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No está la unificación o faltan las tablas de respaldo: no se hizo nada';
  END IF;

  -- 1. Llaves hacia tb_usuarios (las de tb_usuarios hacia otros catálogos no se tocan).
  CREATE TEMPORARY TABLE llaves_usuario AS
    SELECT k.TABLE_NAME AS tabla, k.CONSTRAINT_NAME AS llave,
           GROUP_CONCAT(CONCAT('`', k.COLUMN_NAME, '`') ORDER BY k.ORDINAL_POSITION) AS columnas,
           GROUP_CONCAT(CONCAT('`', k.REFERENCED_COLUMN_NAME, '`') ORDER BY k.ORDINAL_POSITION) AS referidas
      FROM information_schema.KEY_COLUMN_USAGE k
     WHERE k.TABLE_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_NAME = 'tb_usuarios'
     GROUP BY k.TABLE_NAME, k.CONSTRAINT_NAME;
  FOR r IN (SELECT tabla, llave FROM llaves_usuario) DO
    EXECUTE IMMEDIATE CONCAT('ALTER TABLE `', r.tabla, '` DROP FOREIGN KEY `', r.llave, '`');
  END FOR;

  -- 2. Tablas anteriores de vuelta
  RENAME TABLE tb_usuario_respaldo_20261130 TO tb_usuario, tb_usuariocompra_respaldo_20261130 TO tb_usuariocompra;

  -- 3. Cambios hechos después de la migración
  UPDATE tb_usuario o JOIN tb_usuarios n ON n.F_Acceso = 'ALMACEN' AND n.F_IdUsu = o.F_IdUsu
     SET o.F_Pass = n.F_Pass, o.F_Nombre = n.F_Nombre, o.F_Apellido = n.F_Apellido, o.F_ApellidoM = n.F_ApellidoM,
         o.F_Status = IF(n.F_Status IN ('A','S','B'), n.F_Status, 'S'), o.F_TipUsu = n.F_TipUsu, o.F_Correo = n.F_Correo,
         o.F_Proyecto = LEFT(n.F_Proyecto, 20), o.F_FecMod = n.F_FecMod, o.F_Pin = n.F_Pin, o.F_PinFecha = n.F_PinFecha;
  INSERT INTO tb_usuario (F_IdUsu, F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu, F_Juris, F_Correo,
                          F_Area, F_Proyecto, F_FecMod, F_Pin, F_PinFecha)
    SELECT n.F_IdUsu, LEFT(n.F_Usu, 30), n.F_Pass, n.F_Nombre, n.F_Apellido, n.F_ApellidoM, IF(n.F_Status IN ('A','S','B'), n.F_Status, 'S'),
           n.F_TipUsu, n.F_Juris, n.F_Correo, IFNULL(n.F_Area, (SELECT MIN(F_IdArea) FROM tb_area)), LEFT(n.F_Proyecto, 20),
           n.F_FecMod, n.F_Pin, n.F_PinFecha
      FROM tb_usuarios n LEFT JOIN tb_usuario o ON o.F_IdUsu = n.F_IdUsu
     WHERE n.F_Acceso = 'ALMACEN' AND o.F_IdUsu IS NULL;
  UPDATE tb_usuariocompra o
    JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdAnterior = o.F_IdUsu
    JOIN tb_usuarios n ON n.F_IdUsu = m.F_IdNuevo
     SET o.F_Pass = n.F_Pass, o.F_Nombre = n.F_Nombre, o.F_Apellido = LEFT(n.F_Apellido, 100), o.F_ApellidoM = n.F_ApellidoM,
         o.F_Status = IF(n.F_Status IN ('A','S','B'), n.F_Status, 'S'), o.F_TipUsu = n.F_TipUsu, o.F_Correo = n.F_Correo,
         o.F_Proyecto = n.F_Proyecto, o.F_FecMod = n.F_FecMod, o.F_Pin = n.F_Pin, o.F_PinFecha = n.F_PinFecha;
  -- Usuarios de Compras dados de alta después: id nuevo en tb_usuariocompra (se anota para regresar sus órdenes).
  FOR n IN (SELECT u.F_IdUsu FROM tb_usuarios u
              LEFT JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdNuevo = u.F_IdUsu
             WHERE u.F_Acceso = 'COMPRAS' AND m.F_IdNuevo IS NULL ORDER BY u.F_IdUsu) DO
    INSERT INTO tb_usuariocompra (F_Usu, F_Pass, F_Nombre, F_Apellido, F_ApellidoM, F_Status, F_TipUsu, F_Proyecto, F_Correo,
                                  F_FecMod, F_Pin, F_PinFecha)
      SELECT F_Usu, F_Pass, F_Nombre, LEFT(F_Apellido, 100), F_ApellidoM, IF(F_Status IN ('A','S','B'), F_Status, 'S'),
             F_TipUsu, F_Proyecto, F_Correo, F_FecMod, F_Pin, F_PinFecha
        FROM tb_usuarios WHERE F_IdUsu = n.F_IdUsu;
    INSERT INTO tb_usuarios_migracion (F_Acceso, F_IdAnterior, F_IdNuevo) VALUES ('COMPRAS', LAST_INSERT_ID(), n.F_IdUsu);
  END FOR;

  -- 4. Ids de Compras de vuelta en órdenes de compra y permisos por usuario
  UPDATE tb_pedido_sialss p JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdNuevo = p.F_IdUsu
     SET p.F_IdUsu = m.F_IdAnterior;
  IF EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_menu_usuario') THEN
    UPDATE tb_menu_usuario mu
      JOIN tb_menu_opcion o ON o.F_IdOpcion = mu.F_IdOpcion AND o.F_Acceso = 'COMPRAS'
      JOIN tb_usuarios_migracion m ON m.F_Acceso = 'COMPRAS' AND m.F_IdNuevo = mu.F_IdUsu
       SET mu.F_IdUsu = m.F_IdAnterior;
  END IF;

  -- 5. Llaves de vuelta hacia tb_usuario (mismos nombres)
  FOR r IN (SELECT tabla, llave, columnas, referidas FROM llaves_usuario) DO
    EXECUTE IMMEDIATE CONCAT('ALTER TABLE `', r.tabla, '` ADD CONSTRAINT `', r.llave, '` FOREIGN KEY (', r.columnas,
                             ') REFERENCES tb_usuario (', r.referidas, ')');
  END FOR;
  DROP TEMPORARY TABLE llaves_usuario;

  -- 6. Quitar lo nuevo
  DROP TABLE tb_usuarios_migracion;
  DROP TABLE tb_usuarios;
  DROP TABLE IF EXISTS tb_estatus_usuario;
  SELECT (SELECT COUNT(*) FROM tb_usuario) AS usuarios_almacen, (SELECT COUNT(*) FROM tb_usuariocompra) AS usuarios_compras;
END$$
DELIMITER ;
