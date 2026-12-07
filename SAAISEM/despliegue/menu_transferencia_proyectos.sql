-- Opciones "Transferencia entre Proyectos" (Almacén › INVENTARIO) y "Carga de Transferencia entre Proyectos"
-- (Almacén › CARGA DE ARCHIVOS) para los perfiles 100 y 1, los mismos de Redistribución HH. Solo hace falta si ya se
-- ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, que ya las trae). Repetible. Después,
-- reiniciar la aplicación o guardar cualquier cambio en "Menús por Perfil y Usuario".
-- Reversa: menu_transferencia_proyectos_reversa.sql.
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'INVENTARIO', 'Transferencia entre Proyectos', 'hh/transferenciaProyectos.jsp', 0),
    ('ALMACEN', 'CARGA DE ARCHIVOS', 'Carga de Transferencia entre Proyectos', 'CargaArchivoTransferencia.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo), F_Opcion = VALUES(F_Opcion);

INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN tb_tipusuario t ON t.F_IdTipo IN (100, 1)
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('hh/transferenciaProyectos.jsp', 'CargaArchivoTransferencia.jsp');

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url IN ('hh/transferenciaProyectos.jsp', 'CargaArchivoTransferencia.jsp')
 GROUP BY m.F_IdOpcion;
