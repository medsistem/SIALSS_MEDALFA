-- Menú Almacén › PROCESAR: "Procesar Farmacia" (procesarFarmacia.jsp) y "Generar Concentrado" (generarConcentrado.jsp)
-- para los perfiles 100, 1, 2, 3 y 7; al perfil 7 DOCUMENTO Y TRÁFICO también Cambio Contraseña, Mi PIN de Acceso y
-- Manual de Usuario. Correr después de procesar_farmacia.sql (crea el perfil 7).
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya lo
-- trae). Repetible. Después, reiniciar la aplicación o guardar cualquier cambio en "Menús por Perfil y Usuario".
-- Reversa: menu_procesar_reversa.sql.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'PROCESAR', 'Procesar Farmacia', 'procesarFarmacia.jsp', 0),
    ('ALMACEN', 'PROCESAR', 'Generar Concentrado', 'generarConcentrado.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1, 2, 3, 7)
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp');

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo = 7
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('ListaUsuario?Accion=Listausuario', 'MiPin.jsp', 'ManualUsuario.jsp');

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('procesarFarmacia.jsp', 'generarConcentrado.jsp', 'ListaUsuario?Accion=Listausuario', 'MiPin.jsp', 'ManualUsuario.jsp')
 GROUP BY m.F_IdOpcion;
