-- Reversa de procesar_farmacia.sql. Regresar antes el WAR anterior.
-- 1) Lo cargado sin procesar (F_Status 6 CARGADO XLX) pasa a 0, como lo guardaba la carga anterior, para que se pueda
--    remisionar con el WAR anterior.
-- 2) Quita el perfil 7 solo si ningún usuario lo tiene (si lo tienen, se queda y lo dice la consulta del final).
-- Repetible. Antes, correr menu_procesar_reversa.sql si se usó menu_procesar.sql.
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

UPDATE tb_unireq SET F_Status = 0 WHERE F_Status = 6;

DELETE t FROM tb_tipusuario t
 WHERE t.F_IdTipo = 7 AND t.F_DesTipo = 'DOCUMENTO Y TRÁFICO'
   AND NOT EXISTS (SELECT 1 FROM tb_usuarios u WHERE u.F_TipUsu = 7);

SELECT (SELECT COUNT(*) FROM tb_tipusuario WHERE F_IdTipo = 7) perfil_7_queda,
       (SELECT COUNT(*) FROM tb_usuarios WHERE F_TipUsu = 7) usuarios_con_perfil_7,
       (SELECT COUNT(*) FROM tb_unireq WHERE F_Status = 6) cargados_sin_procesar;
