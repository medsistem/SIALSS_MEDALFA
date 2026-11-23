-- Módulo CONFIGURACIÓN del menú (Almacén): Alta de Proyecto, Selección de Empresa, Menús por Perfil y Usuario y
-- Perfiles de Usuario. Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de
-- menu-roles.csv, que ya trae el módulo). Es repetible: mueve las opciones que existan y da de alta las que falten
-- con los perfiles de menu-roles.csv; no quita perfiles ni permisos por usuario que ya tengan.
-- Después de ejecutarlo, reiniciar la aplicación o guardar cualquier cambio en "Menús por Perfil y Usuario".
USE `sialss_mdf`;
SET NAMES utf8mb4;

INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana) VALUES
    ('ALMACEN', 'CONFIGURACIÓN', 'Alta de Proyecto', 'ProyectoNuevo.jsp', 0),
    ('ALMACEN', 'CONFIGURACIÓN', 'Selección de Empresa', 'SeleccionEmpresa.jsp', 0),
    ('ALMACEN', 'CONFIGURACIÓN', 'Menús por Perfil y Usuario', 'MenuRoles.jsp', 0),
    ('ALMACEN', 'CONFIGURACIÓN', 'Perfiles de Usuario', 'PerfilesUsuario.jsp', 0)
ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo);

-- Perfiles de menu-roles.csv (solo los que existan en tb_tipusuario).
INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
SELECT m.F_IdOpcion, t.F_IdTipo
  FROM tb_menu_opcion m
  JOIN (SELECT 'ProyectoNuevo.jsp' url, '100' tipo UNION ALL SELECT 'ProyectoNuevo.jsp', '1'
        UNION ALL SELECT 'ProyectoNuevo.jsp', '5'
        UNION ALL SELECT 'SeleccionEmpresa.jsp', '100' UNION ALL SELECT 'SeleccionEmpresa.jsp', '1'
        UNION ALL SELECT 'SeleccionEmpresa.jsp', '5'
        UNION ALL SELECT 'MenuRoles.jsp', '100'
        UNION ALL SELECT 'PerfilesUsuario.jsp', '100') p ON p.url = m.F_Url
  JOIN tb_tipusuario t ON t.F_IdTipo = p.tipo
 WHERE m.F_Acceso = 'ALMACEN';

SELECT m.F_IdOpcion, m.F_Modulo, m.F_Opcion, GROUP_CONCAT(p.F_TipUsu ORDER BY p.F_TipUsu + 0) perfiles
  FROM tb_menu_opcion m LEFT JOIN tb_menu_perfil p ON p.F_IdOpcion = m.F_IdOpcion
 WHERE m.F_Acceso = 'ALMACEN'
   AND m.F_Url IN ('ProyectoNuevo.jsp', 'SeleccionEmpresa.jsp', 'MenuRoles.jsp', 'PerfilesUsuario.jsp')
 GROUP BY m.F_IdOpcion;

-- Reversa (regresa las opciones a sus módulos anteriores; las dadas de alta aquí se pueden dar de baja con F_Status = 'B'):
-- UPDATE tb_menu_opcion SET F_Modulo = 'CATÁLOGOS' WHERE F_Acceso = 'ALMACEN' AND F_Url = 'ProyectoNuevo.jsp';
-- UPDATE tb_menu_opcion SET F_Modulo = 'USUARIO' WHERE F_Acceso = 'ALMACEN' AND F_Url IN ('MenuRoles.jsp', 'PerfilesUsuario.jsp');
