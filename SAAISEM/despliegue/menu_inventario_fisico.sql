-- Opciones del inventario físico y cíclico en Almacén › INVENTARIO para los perfiles 100 y 1 (los mismos de
-- Redistribución HH). Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de
-- menu-roles.csv, que ya las trae). Repetible. Después, reiniciar la aplicación o guardar cualquier cambio en
-- "Menús por Perfil y Usuario". Para que otros perfiles cuenten, marcar "Captura de Conteo" en esa pantalla.
-- Reversa: menu_inventario_fisico_reversa.sql.
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'INVENTARIO', 'Planeación de Inventarios', 'InventarioPlaneacion.jsp', 0),
    ('ALMACEN', 'INVENTARIO', 'Captura de Conteo', 'InventarioConteo.jsp', 0),
    ('ALMACEN', 'INVENTARIO', 'Revisión y Ajuste de Inventario', 'InventarioRevision.jsp', 0),
    ('ALMACEN', 'INVENTARIO', 'Reporte de Exactitud', 'InventarioExactitud.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo), F_Opcion = VALUES(F_Opcion);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1)
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('InventarioPlaneacion.jsp', 'InventarioConteo.jsp', 'InventarioRevision.jsp', 'InventarioExactitud.jsp');

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('InventarioPlaneacion.jsp', 'InventarioConteo.jsp', 'InventarioRevision.jsp', 'InventarioExactitud.jsp')
 GROUP BY m.F_IdOpcion;
