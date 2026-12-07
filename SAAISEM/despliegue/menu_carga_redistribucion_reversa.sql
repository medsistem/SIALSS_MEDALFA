-- Reversa de menu_carga_redistribucion.sql: quita la opción "Carga de Redistribución" y sus permisos.
SET NAMES utf8mb4;

DELETE u FROM tb_menu_usuario u JOIN tb_menu_opcion m ON m.F_IdOpcion = u.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CargaArchivoRedistribucion.jsp';
DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CargaArchivoRedistribucion.jsp';
DELETE FROM tb_menu_opcion WHERE F_Acceso = 'ALMACEN' AND F_Url = 'CargaArchivoRedistribucion.jsp';
