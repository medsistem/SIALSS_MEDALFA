-- Reversa de menu_procesar.sql: quita las dos opciones de PROCESAR (con sus permisos por perfil y por usuario) y lo
-- que se le dio al perfil 7 en Usuario. No toca tb_unireq ni el perfil (ver procesar_farmacia_reversa.sql). Repetible.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

DELETE u FROM tb_menu_usuario u JOIN tb_menu_opcion m ON m.F_IdOpcion = u.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp');
DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp');
DELETE FROM tb_menu_opcion WHERE F_Acceso = 'ALMACEN' AND F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp');
DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
 WHERE p.F_TipUsu = 7 AND m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('ListaUsuario?Accion=Listausuario', 'MiPin.jsp', 'ManualUsuario.jsp');

SELECT COUNT(*) opciones_restantes FROM tb_menu_opcion WHERE F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp');
