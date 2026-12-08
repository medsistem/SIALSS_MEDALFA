-- Reversa de menu_inventario_fisico.sql: quita las 4 opciones del inventario físico del menú (perfiles y usuarios).
SET NAMES utf8mb4;
DELETE mp FROM tb_menu_perfil mp JOIN tb_menu_opcion m ON m.F_IdOpcion = mp.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('InventarioPlaneacion.jsp', 'InventarioConteo.jsp', 'InventarioRevision.jsp', 'InventarioExactitud.jsp');
DELETE mu FROM tb_menu_usuario mu JOIN tb_menu_opcion m ON m.F_IdOpcion = mu.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('InventarioPlaneacion.jsp', 'InventarioConteo.jsp', 'InventarioRevision.jsp', 'InventarioExactitud.jsp');
DELETE FROM tb_menu_opcion
 WHERE F_Acceso = 'ALMACEN'
   AND F_Url IN ('InventarioPlaneacion.jsp', 'InventarioConteo.jsp', 'InventarioRevision.jsp', 'InventarioExactitud.jsp');
