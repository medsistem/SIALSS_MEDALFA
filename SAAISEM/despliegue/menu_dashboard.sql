-- Módulo DASHBOARD del menú (Almacén): Dashboard de Entradas y Dashboard de Salidas (solo lectura, tb_movinv).
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya
-- trae el módulo). Es repetible: da de alta las opciones que falten con los perfiles de menu-roles.csv
-- (100, 1, 2, 3, 5, 6 y 17, los mismos de Semaforización y Kardex) y no quita perfiles ni permisos por usuario.
-- Después de ejecutarlo, reiniciar la aplicación o guardar cualquier cambio en "Menús por Perfil y Usuario".
USE `sialss_mdf`;
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'DASHBOARD', 'Dashboard de Entradas', 'DashboardEntradas.jsp', 0),
    ('ALMACEN', 'DASHBOARD', 'Dashboard de Salidas', 'DashboardSalidas.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

-- Perfiles de menu-roles.csv (solo los que existan en tb_tipusuario).
INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN (SELECT 'DashboardEntradas.jsp' url, '100' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '1' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '2' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '3' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '5' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '6' tipo
        UNION ALL SELECT 'DashboardEntradas.jsp' url, '17' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '100' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '1' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '2' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '3' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '5' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '6' tipo
        UNION ALL SELECT 'DashboardSalidas.jsp' url, '17' tipo) p ON p.url = m.F_Url
  JOIN tb_tipusuario t ON t.F_IdTipo = p.tipo
 WHERE m.F_Acceso = 'ALMACEN';

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('DashboardEntradas.jsp', 'DashboardSalidas.jsp')
 GROUP BY m.F_IdOpcion;

-- Reversa (oculta las dos opciones sin borrar nada):
-- UPDATE tb_menu_opcion SET F_Status = 'B' WHERE F_Acceso = 'ALMACEN' AND F_Url IN ('DashboardEntradas.jsp', 'DashboardSalidas.jsp');
