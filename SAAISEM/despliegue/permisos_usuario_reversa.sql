-- Reversa de permisos_usuario.sql: borra tb_permiso_usuario y tb_permiso. Antes, regresar el WAR anterior (el nuevo
-- deja sin permisos especiales a todos si las tablas no existen). Repetible.
DROP TABLE IF EXISTS tb_permiso_usuario;
DROP TABLE IF EXISTS tb_permiso;
