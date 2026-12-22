-- Procedimiento imprimefolio_costos: datos de la remisión con costos para reportes/ImprimeFoliosCostos.jasper
-- (Imprimir remisión con costos, servlet ImprimeFolioCostos). Igual que Administración de Remisiones, que imprime con
-- CALL imprimefolio(...): el reporte llama al procedimiento y ya no se usa la tabla temporal tb_imprefolio.
-- Un solo criterio para todos los proyectos (decisión del 22/12/2026):
--   * costo unitario: el de la clave en tb_catalogoprecios del proyecto; si no tiene, tb_medica.F_Costo;
--   * monto del renglón: cantidad surtida × costo unitario;
--   * IVA 16 % a todo lo que no es medicamento (tb_medica.F_TipMed distinto de 2504);
--   * entran todos los tipos de insumo (medicamento, material de curación y equipos).
-- Un renglón por clave, lote, caducidad y origen (como antes). Los totales (piezas, subtotal, IVA y total) van repetidos
-- en cada renglón; F_TotalNum es el total sin formato para escribirlo con letra en el servlet.
-- Solo lee. Repetible. Correr antes del WAR. Reversa: imprimefolio_costos_reversa.sql.
-- Autor: sistemas_cedis. Actualizado: 22/12/2026.
SET NAMES utf8mb4;

-- Formato de pesos de los reportes de remisión: "$ 1'234,567.89" (apóstrofo en los millones), como hacía el reporte.
DROP FUNCTION IF EXISTS fmt_pesos_remision;
DELIMITER $$
CREATE FUNCTION fmt_pesos_remision(p_valor DECIMAL(20, 2)) RETURNS VARCHAR(40)
    DETERMINISTIC NO SQL
    COMMENT 'Formato $ con apóstrofo en millones para remisiones (sistemas_cedis, 22/12/2026)'
BEGIN
    DECLARE s VARCHAR(40) DEFAULT FORMAT(IFNULL(p_valor, 0), 2);
    IF LENGTH(s) > 10 THEN
        RETURN CONCAT('$ ', REPLACE(SUBSTR(s, 1, LENGTH(s) - 7), ',', ''''), SUBSTR(s, LENGTH(s) - 6));
    END IF;
    RETURN CONCAT('$ ', s);
END$$
DELIMITER ;

DROP PROCEDURE IF EXISTS imprimefolio_costos;

DELIMITER $$
CREATE PROCEDURE imprimefolio_costos(IN p_folio INT, IN p_proyecto INT)
    READS SQL DATA
    COMMENT 'Remisión con costos para ImprimeFoliosCostos.jasper (sistemas_cedis, 22/12/2026)'
BEGIN
    SELECT r.F_NomCli, r.F_Direc, r.F_ClaDoc, r.F_FecEnt, r.F_ClaPro, r.F_DesPro, r.F_ClaLot, r.F_FecCad,
           FORMAT(r.cant_req, 0) AS F_CantReq,
           FORMAT(r.cant_sur, 0) AS F_CantSur,
           FORMAT(r.costo, 2) AS F_Costo,
           fmt_pesos_remision(r.monto) AS F_Monto,
           r.F_Obs, r.F_Obs AS Observa, r.F_Elabo, r.F_Razon, r.F_Proyecto,
           FORMAT(SUM(r.cant_sur) OVER (), 0) AS F_Piezas,
           fmt_pesos_remision(SUM(r.monto) OVER () + SUM(r.iva) OVER ()) AS F_MontoT,
           fmt_pesos_remision(SUM(r.iva) OVER ()) AS F_Iva,
           '' AS F_Letra,
           fmt_pesos_remision(SUM(r.monto) OVER ()) AS F_Subtotal,
           r.F_Presentacion, r.F_Contrato, r.F_OC, r.F_RedF, r.F_Encabezado, r.F_Folio, r.F_Juris, r.F_Muni,
           r.F_ClaCli, r.F_Clues,
           ROUND(SUM(r.monto) OVER () + SUM(r.iva) OVER (), 2) AS F_TotalNum
      FROM (
            SELECT d.*, ROUND(d.cant_sur * d.costo, 2) AS monto,
                   IF(d.tipmed = '2504', 0, ROUND(ROUND(d.cant_sur * d.costo, 2) * 0.16, 2)) AS iva
              FROM (
                    SELECT F.F_ClaCli, U.F_NomCli, U.F_Direc,
                           CONCAT(IFNULL(PS.F_Nomenclatura, ''), F.F_ClaDoc) AS F_ClaDoc,
                           DATE_FORMAT(MAX(F.F_FecEnt), '%d/%m/%Y') AS F_FecEnt,
                           F.F_ClaPro,
                           SUBSTR(IFNULL(REPLACE(MAX(CPR.F_DesPro), '\n', ' '), MAX(M.F_DesPro)), 1, 333) AS F_DesPro,
                           L.F_ClaLot, DATE_FORMAT(L.F_FecCad, '%d/%m/%Y') AS F_FecCad,
                           SUM(F.F_CantReq) AS cant_req, SUM(F.F_CantSur) AS cant_sur,
                           IFNULL(MAX(CPR.F_Costo), IFNULL(MAX(M.F_Costo), 0)) AS costo,
                           MAX(M.F_TipMed) AS tipmed,
                           (SELECT CONCAT(O.F_Obser, ' - ', O.F_Tipo) FROM tb_obserfact O
                             WHERE O.F_IdFact = F.F_ClaDoc AND O.F_Proyecto = F.F_Proyecto LIMIT 1) AS F_Obs,
                           DATE_FORMAT(MAX(F.F_FecApl), '%d/%m/%Y') AS F_Elabo,
                           U.F_Razon, PS.F_DesProy AS F_Proyecto,
                           IFNULL(MAX(CPR.F_Presentacion), MAX(M.F_PrePro)) AS F_Presentacion,
                           MAX(F.F_Contrato) AS F_Contrato, MAX(F.F_OC) AS F_OC,
                           IF(EXISTS (SELECT 1 FROM tb_redfria RF WHERE RF.F_ClaPro = F.F_ClaPro),
                              'image/red_fria.jpg', 'image/Nored_fria.jpg') AS F_RedF,
                           PS.F_Encabezado, CAST(F.F_ClaDoc AS CHAR) AS F_Folio,
                           IFNULL(J.F_DesJurIS, '') AS F_Juris, IFNULL(MU.F_DesMunIS, '') AS F_Muni,
                           U.F_Clues
                      FROM tb_factura F
                     INNER JOIN tb_lote L ON F.F_Lote = L.F_FolLot AND F.F_Ubicacion = L.F_Ubica AND F.F_ClaPro = L.F_ClaPro
                     INNER JOIN tb_uniatn U ON F.F_ClaCli = U.F_ClaCli
                     INNER JOIN tb_medica M ON F.F_ClaPro = M.F_ClaPro
                     INNER JOIN tb_proyectos PS ON F.F_Proyecto = PS.F_Id
                      LEFT JOIN (SELECT F_ClaPro, F_Proyecto, MAX(F_DesPro) AS F_DesPro, MAX(F_Costo) AS F_Costo,
                                        MAX(F_Presentacion) AS F_Presentacion
                                   FROM tb_catalogoprecios GROUP BY F_ClaPro, F_Proyecto) CPR
                             ON CPR.F_ClaPro = F.F_ClaPro AND CPR.F_Proyecto = L.F_Proyecto
                      LEFT JOIN tb_juriis J ON U.F_ClaJur = J.F_ClaJurIS
                      LEFT JOIN tb_muniis MU ON U.F_ClaMun = MU.F_ClaMunIS AND U.F_ClaJur = MU.F_JurMunIS
                     WHERE F.F_ClaDoc = p_folio AND F.F_Proyecto = p_proyecto AND F.F_DocAnt != '1'
                     GROUP BY F.F_ClaCli, U.F_NomCli, U.F_Direc, F.F_ClaDoc, F.F_ClaPro, L.F_ClaLot, L.F_FecCad, L.F_Origen,
                              U.F_Razon, PS.F_DesProy, PS.F_Nomenclatura, PS.F_Encabezado, J.F_DesJurIS, MU.F_DesMunIS,
                              U.F_Clues, F.F_Proyecto
                   ) d
           ) r
     ORDER BY r.F_RedF ASC, r.F_ClaPro + 0, r.F_ClaPro, r.F_ClaLot;
END$$
DELIMITER ;

-- Comprobación: deben existir los dos.
SELECT ROUTINE_TYPE, ROUTINE_NAME, ROUTINE_COMMENT FROM information_schema.routines
 WHERE ROUTINE_SCHEMA = DATABASE() AND ROUTINE_NAME IN ('imprimefolio_costos', 'fmt_pesos_remision');
