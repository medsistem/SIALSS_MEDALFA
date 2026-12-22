-- Menú PROCESAR (Procesar Farmacia y Generar Concentrado), como SIALSS IMSS. 21/12/2026.
-- 1) Crea el perfil 7 DOCUMENTO Y TRÁFICO (tb_tipusuario). Si el 7 ya existe con otro nombre no lo cambia: revisar
--    la consulta del final.
-- 2) Desde este WAR, Carga de Requerimiento guarda en tb_unireq con F_Status 6 (CARGADO XLX) y el requerimiento se
--    remisiona hasta procesarlo en Procesar Farmacia (pasa a 0 PROCESADO). Lo que ya está en 0 no cambia.
--    No crea ni cambia columnas (las inserciones antiguas a tb_unireq son por posición).
-- Repetible. Correr antes del WAR. Reversa: procesar_farmacia_reversa.sql. El menú: menu_procesar.sql (si el menú
-- usa las tablas tb_menu_*).
-- Autor: sistemas_cedis. Actualizado: 21/12/2026.
SET NAMES utf8mb4;

INSERT INTO tb_tipusuario (F_IdTipo, F_DesTipo, F_Status) VALUES (7, 'DOCUMENTO Y TRÁFICO', 'A')
ON DUPLICATE KEY UPDATE F_IdTipo = F_IdTipo;

-- Comprobación: el perfil 7 y los requerimientos por estatus (6 cargado, 5 recibido, 0 procesado, 2 remisionado).
SELECT F_IdTipo, F_DesTipo, F_Status FROM tb_tipusuario WHERE F_IdTipo = 7;
SELECT F_Status, COUNT(*) renglones, MIN(F_Fecha) primera_entrega, MAX(F_Fecha) ultima_entrega
  FROM tb_unireq GROUP BY F_Status ORDER BY F_Status;
