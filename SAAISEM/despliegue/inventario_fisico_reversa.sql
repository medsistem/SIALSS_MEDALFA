-- Reversa de inventario_fisico.sql: borra las tablas del inventario físico (con sus conteos) y el permiso
-- INV_AUTORIZA_AJUSTE. Los ajustes ya aplicados quedan en tb_movinv y tb_lote (conceptos 13 y 68).
SET NAMES utf8mb4;
DROP TABLE IF EXISTS tb_inv_fisico_lote;
DROP TABLE IF EXISTS tb_inv_fisico_ubica;
DROP TABLE IF EXISTS tb_inv_fisico;
DELETE FROM tb_permiso_usuario WHERE F_Permiso = 'INV_AUTORIZA_AJUSTE';
DELETE FROM tb_permiso WHERE F_Permiso = 'INV_AUTORIZA_AJUSTE';
