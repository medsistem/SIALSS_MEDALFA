-- Reversa de menu_catalogo_ubicaciones.sql: quita las dos opciones del menú (y sus permisos por perfil y por usuario,
-- si los hay). No toca tb_ubica: lo dado de alta o modificado se queda. Repetible.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

DELETE u FROM tb_menu_usuario u JOIN tb_menu_opcion m ON m.F_IdOpcion = u.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp');
DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp');
DELETE FROM tb_menu_opcion WHERE F_Acceso = 'ALMACEN' AND F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp');

SELECT COUNT(*) opciones_restantes FROM tb_menu_opcion WHERE F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp');
