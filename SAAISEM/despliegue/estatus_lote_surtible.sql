-- Estados surtibles del lote (16/12/2026). Repetible. Reversa: estatus_lote_surtible_reversa.sql
-- Requiere estatus_lote.sql. Se aplica ANTES de instalar el WAR: las remisiones consultan F_Surtible.
-- Permisos: ALTER, CREATE, INSERT, UPDATE y TRIGGER.
--   1. tb_estatus_lote.F_Surtible: 1 = el lote puede salir en una remisión NORMAL o de PRÓXIMOS.
--   2. Estados nuevos: RECHAZADO (20), DEVOLUCIÓN (21) y RETIRO (22). Ninguno es surtible.
--   3. tb_lote_estatus_hist: historial de cambios de estado (pantalla Estado de Lote).
--   4. Disparador lote_hereda_estado: un renglón nuevo de tb_lote (reubicación, devolución) que no dice su estado
--      toma el del lote si está en CUARENTENA o RETIRO, o si todo su folio está en un estado no surtible.
--      Los lotes genéricos (S/L, SIN SERIE…) se comparan solo por folio; la misma lista está en EstadoLoteServlet.
SET NAMES utf8mb3;

ALTER TABLE tb_estatus_lote
  ADD COLUMN IF NOT EXISTS F_Surtible TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1 = se puede remisionar';

INSERT INTO tb_estatus_lote (F_IdEstatus, F_Estatus, F_Aplica) VALUES
  (20, 'RECHAZADO',  'AMBOS'),
  (21, 'DEVOLUCIÓN', 'AMBOS'),
  (22, 'RETIRO',     'AMBOS')
ON DUPLICATE KEY UPDATE F_Estatus = VALUES(F_Estatus), F_Aplica = VALUES(F_Aplica);

-- VIGENTE, RED FRÍA, APE, CONTROLADO, PRÓXIMO A CADUCAR, PRORROGADO, OPERATIVO y DISPONIBLE.
UPDATE tb_estatus_lote SET F_Surtible = (F_IdEstatus IN (1, 6, 7, 8, 9, 10, 18, 19));

CREATE TABLE IF NOT EXISTS tb_lote_estatus_hist (
  F_Id          BIGINT NOT NULL AUTO_INCREMENT,
  F_IdLote      INT NOT NULL COMMENT 'tb_lote.F_IdLote',
  F_ClaPro      VARCHAR(40) NOT NULL,
  F_ClaLot      VARCHAR(250) NOT NULL,
  F_FolLot      INT NOT NULL,
  F_Ubica       VARCHAR(100) NOT NULL,
  F_ExiLot      INT NOT NULL COMMENT 'Existencia al cambiar',
  F_EstAnterior INT NOT NULL,
  F_EstNuevo    INT NOT NULL,
  F_Motivo      VARCHAR(250) NOT NULL DEFAULT '',
  F_Usuario     VARCHAR(100) NOT NULL,
  F_Fecha       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (F_Id),
  KEY idx_hist_lote (F_IdLote),
  KEY idx_hist_clave (F_ClaPro, F_ClaLot)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci COMMENT='Historial de estado del lote';

CREATE OR REPLACE TRIGGER lote_hereda_estado BEFORE INSERT ON tb_lote FOR EACH ROW
SET NEW.F_IdEstatus = IF(NEW.F_IdEstatus <> 1, NEW.F_IdEstatus, COALESCE(
  (SELECT MAX(l.F_IdEstatus) FROM tb_lote l
    WHERE l.F_ClaPro = NEW.F_ClaPro AND l.F_IdEstatus IN (4, 22) AND (l.F_FolLot = NEW.F_FolLot
       OR (l.F_ClaLot = NEW.F_ClaLot AND TRIM(NEW.F_ClaLot) NOT IN
           ('', 'X', 'S/L', 'SL', 'SIN LOTE', 'S/N', 'SN', 'S/S', 'SIN SERIE', 'N/A', 'NA')))),
  (SELECT IF(MAX(e.F_Surtible) = 0, MAX(l.F_IdEstatus), NULL)
     FROM tb_lote l JOIN tb_estatus_lote e ON e.F_IdEstatus = l.F_IdEstatus
    WHERE l.F_ClaPro = NEW.F_ClaPro AND l.F_FolLot = NEW.F_FolLot),
  1));

-- Comprobación: lotes con existencia por estado. Los de F_Surtible = 0 dejan de salir en remisiones NORMAL y PRÓXIMOS.
SELECT e.F_IdEstatus, e.F_Estatus, e.F_Surtible, COUNT(l.F_IdLote) AS renglones, IFNULL(SUM(l.F_ExiLot), 0) AS piezas
  FROM tb_estatus_lote e LEFT JOIN tb_lote l ON l.F_IdEstatus = e.F_IdEstatus AND l.F_ExiLot > 0
 GROUP BY e.F_IdEstatus ORDER BY e.F_IdEstatus;
