-- Opción "Reglas por Proyecto" (Almacén › CONFIGURACIÓN) para los perfiles 100, 1 y 5, los mismos de Alta de Proyecto.
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya la trae).
-- Repetible. Después, reiniciar la aplicación. Reversa: menu_reglas_proyecto_reversa.sql.
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'CONFIGURACIÓN', 'Reglas por Proyecto', 'ReglasProyecto.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo), F_Opcion = VALUES(F_Opcion);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1, 5)
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'ReglasProyecto.jsp';

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'ReglasProyecto.jsp' GROUP BY m.F_IdOpcion;
