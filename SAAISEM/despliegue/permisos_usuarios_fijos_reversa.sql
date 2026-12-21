-- Reversa de permisos_usuarios_fijos.sql (21/12/2026). Autor: sistemas_cedis. Antes, regresar el WAR anterior: el
-- nuevo deja sin esos permisos a quien no esté en tb_permiso_usuario. Repetible. No toca los demás permisos.
SET NAMES utf8mb4;

DELETE FROM tb_permiso_usuario
 WHERE F_Permiso IN ('DEVO_CANCELACION', 'MODFOLIO_CANCELACION', 'DEVO_FACTURAS', 'DEVOLUCION_GLOBAL',
                     'OC_ABRIR_CLAVE', 'UBICA_CONSULTA_CH');
DELETE FROM tb_permiso
 WHERE F_Permiso IN ('DEVO_CANCELACION', 'MODFOLIO_CANCELACION', 'DEVO_FACTURAS', 'DEVOLUCION_GLOBAL',
                     'OC_ABRIR_CLAVE', 'UBICA_CONSULTA_CH');

SELECT COUNT(*) AS quedan FROM tb_permiso
 WHERE F_Permiso IN ('DEVO_CANCELACION', 'MODFOLIO_CANCELACION', 'DEVO_FACTURAS', 'DEVOLUCION_GLOBAL',
                     'OC_ABRIR_CLAVE', 'UBICA_CONSULTA_CH');
