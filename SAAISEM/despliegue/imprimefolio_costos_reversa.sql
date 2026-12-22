-- Reversa de imprimefolio_costos.sql: quita el procedimiento y la función de formato. Correr después de regresar al
-- WAR anterior (el WAR nuevo los necesita para imprimir la remisión con costos). Repetible.
-- Autor: sistemas_cedis. Actualizado: 22/12/2026.
DROP PROCEDURE IF EXISTS imprimefolio_costos;
DROP FUNCTION IF EXISTS fmt_pesos_remision;
SELECT COUNT(*) AS deben_ser_0 FROM information_schema.routines
 WHERE ROUTINE_SCHEMA = DATABASE() AND ROUTINE_NAME IN ('imprimefolio_costos', 'fmt_pesos_remision');
