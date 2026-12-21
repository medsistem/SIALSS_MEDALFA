-- Reversa de menu_catalogos_origen_tipo.sql: quita las dos opciones del menú (y sus permisos por perfil y por usuario,
-- si los hay). No toca tb_origen ni tb_tipmed: lo dado de alta se queda. Repetible.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

DELETE u FROM tb_menu_usuario u JOIN tb_menu_opcion m ON m.F_IdOpcion = u.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoOrigen.jsp', 'catalogoTipoMedicamento.jsp');
DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoOrigen.jsp', 'catalogoTipoMedicamento.jsp');
DELETE FROM tb_menu_opcion WHERE F_Acceso = 'ALMACEN' AND F_Url IN ('catalogoOrigen.jsp', 'catalogoTipoMedicamento.jsp');

SELECT COUNT(*) opciones_restantes FROM tb_menu_opcion WHERE F_Url IN ('catalogoOrigen.jsp', 'catalogoTipoMedicamento.jsp');
