-- Quita del menú la opción "Marbetes Surtido Juris (APAGADO)" (Almacén › PDF), que apuntaba a
-- Marbetes/genMarbeteSur.jsp, una página que ya no existe en el proyecto (daba error 404 en las pruebas).
-- Solo hace falta si ya se ejecutó menu_roles_tablas.sql (sin esas tablas el menú sale de menu-roles.csv, de donde
-- ya se quitó). Es repetible y no toca ninguna otra opción.
USE `sialss_mdf`;
SET NAMES utf8mb4;

-- Da de baja (no borra) la opción y sus permisos por perfil/usuario quedan sin efecto al estar la opción en 'B'.
UPDATE tb_menu_opcion
   SET F_Status = 'B'
 WHERE F_Acceso = 'ALMACEN' AND F_Url = 'Marbetes/genMarbeteSur.jsp';

SELECT F_IdOpcion, F_Modulo, F_Opcion, F_Url, F_Status
  FROM tb_menu_opcion
 WHERE F_Acceso = 'ALMACEN' AND F_Url = 'Marbetes/genMarbeteSur.jsp';

-- Reversa (volver a mostrarla, solo si se restaura la página):
-- UPDATE tb_menu_opcion SET F_Status = 'A' WHERE F_Acceso = 'ALMACEN' AND F_Url = 'Marbetes/genMarbeteSur.jsp';
