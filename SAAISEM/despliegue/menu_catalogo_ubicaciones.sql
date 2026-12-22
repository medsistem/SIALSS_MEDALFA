-- Opciones "Catálogo de Ubicaciones" (Almacén › CATÁLOGOS, catalogoUbicaciones.jsp: consulta, alta y modificación de
-- tb_ubica) y "Carga de Ubicaciones" (Almacén › CARGA DE ARCHIVOS, CargaArchivoUbicaciones.jsp), para los perfiles 100,
-- 1 y 5 (superusuario y administradores).
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya las
-- trae). Repetible. No crea ni cambia tablas. Después, reiniciar la aplicación o guardar cualquier cambio en
-- "Menús por Perfil y Usuario". Reversa: menu_catalogo_ubicaciones_reversa.sql.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'CATÁLOGOS', 'Catálogo de Ubicaciones', 'catalogoUbicaciones.jsp', 0),
    ('ALMACEN', 'CARGA DE ARCHIVOS', 'Carga de Ubicaciones', 'CargaArchivoUbicaciones.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1, 5)
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp');

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('catalogoUbicaciones.jsp', 'CargaArchivoUbicaciones.jsp')
 GROUP BY m.F_IdOpcion;
