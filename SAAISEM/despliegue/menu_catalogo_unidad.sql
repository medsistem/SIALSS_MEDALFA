-- Opción "Catálogo por Unidad" (Almacén › CATÁLOGOS) para perfiles 100, 1 y 5 (superusuario y administradores).
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya la
-- trae). Repetible. Requiere catalogo_unidad.sql. Después, reiniciar la aplicación o guardar cualquier cambio en
-- "Menús por Perfil y Usuario".
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'CATÁLOGOS', 'Catálogo por Unidad', 'CatalogoPorUnidad.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1, 5)
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CatalogoPorUnidad.jsp';

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CatalogoPorUnidad.jsp'
 GROUP BY m.F_IdOpcion;

-- Reversa: DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
--            WHERE m.F_Url = 'CatalogoPorUnidad.jsp'; DELETE FROM tb_menu_opcion WHERE F_Url = 'CatalogoPorUnidad.jsp';
