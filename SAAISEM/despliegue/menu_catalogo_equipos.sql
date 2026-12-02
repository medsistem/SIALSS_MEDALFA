-- Opción "Catálogo de Equipos" (CATÁLOGOS) en Almacén y Compras, con los mismos perfiles que "Catálogo de Medicamento"
-- (medicamento.jsp). Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de
-- menu-roles.csv, que ya la trae). Repetible. Después, reiniciar la aplicación o guardar cualquier cambio en
-- "Menús por Perfil y Usuario".
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana)
SELECT m.F_Acceso, m.F_Modulo, 'Catálogo de Equipos', 'catalogoEquipos.jsp', m.F_Ventana
  FROM tb_menu_opcion m
 WHERE m.F_Url = 'medicamento.jsp'
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT e.F_IdOpcion, p.F_TipUsu
  FROM tb_menu_opcion m
  JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
  JOIN tb_menu_opcion e ON e.F_Acceso = m.F_Acceso AND e.F_Url = 'catalogoEquipos.jsp'
 WHERE m.F_Url = 'medicamento.jsp';

SELECT m.F_IdOpcion, m.F_Acceso, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Url IN ('medicamento.jsp', 'catalogoEquipos.jsp')
 GROUP BY m.F_IdOpcion;

-- Reversa: DELETE p FROM tb_menu_perfil p JOIN tb_menu_opcion m ON m.F_IdOpcion = p.F_IdOpcion
--            WHERE m.F_Url = 'catalogoEquipos.jsp'; DELETE FROM tb_menu_opcion WHERE F_Url = 'catalogoEquipos.jsp';
