-- Reversa de citas_entrega.sql: quita la opción del menú y BORRA las tablas de la agenda de citas con sus datos.
-- Respaldar antes tb_cita_entrega, tb_cita_inhabil y tb_cita_vehiculo si tienen información.
USE `sialss_mdf`;
SET NAMES utf8mb4;

SET @hayMenu = (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_menu_opcion');
SET @sql = IF(@hayMenu = 0, 'DO 0',
    "DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
      WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CitasEntrega.jsp'");
PREPARE p FROM @sql; EXECUTE p; DEALLOCATE PREPARE p;
SET @sql = IF(@hayMenu = 0, 'DO 0',
    "DELETE u FROM tb_menu_usuario u JOIN tb_menu_opcion m ON m.F_IdOpcion = u.F_IdOpcion
      WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CitasEntrega.jsp'");
PREPARE p FROM @sql; EXECUTE p; DEALLOCATE PREPARE p;
SET @sql = IF(@hayMenu = 0, 'DO 0', "DELETE FROM tb_menu_opcion WHERE F_Acceso = 'ALMACEN' AND F_Url = 'CitasEntrega.jsp'");
PREPARE p FROM @sql; EXECUTE p; DEALLOCATE PREPARE p;

DROP TABLE IF EXISTS tb_cita_entrega;
DROP TABLE IF EXISTS tb_cita_inhabil;
DROP TABLE IF EXISTS tb_cita_vehiculo;
