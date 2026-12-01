-- Estado del lote (30/11/2026). Repetible. Reversa: estatus_lote_reversa.sql
-- Catálogo tb_estatus_lote (F_Aplica: MEDICAMENTO, EQUIPO o AMBOS), columna tb_lote.F_IdEstatus y
-- tb_compratemp.F_IdEstatus (lo que captura la Entrada Manual hasta que se verifica la compra).
-- Medicamentos entran como VIGENTE (1) y equipos como DISPONIBLE (19), salvo que el usuario elija otro.
-- Los lotes que ya existen quedan VIGENTE; los de equipos (tb_equipo) quedan DISPONIBLE.

CREATE TABLE IF NOT EXISTS tb_estatus_lote (
  F_IdEstatus INT NOT NULL,
  F_Estatus   VARCHAR(40) NOT NULL,
  F_Aplica    ENUM('MEDICAMENTO','EQUIPO','AMBOS') NOT NULL DEFAULT 'MEDICAMENTO',
  F_Activo    TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (F_IdEstatus),
  UNIQUE KEY uk_estatus_lote (F_Estatus)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci COMMENT='Estado del lote';

INSERT INTO tb_estatus_lote (F_IdEstatus, F_Estatus, F_Aplica) VALUES
  (1,  'VIGENTE',           'MEDICAMENTO'),
  (2,  'CADUCADO',          'MEDICAMENTO'),
  (3,  'MERMA',             'MEDICAMENTO'),
  (4,  'CUARENTENA',        'MEDICAMENTO'),
  (5,  'DESTRUCCIÓN',       'MEDICAMENTO'),
  (6,  'RED FRÍA',          'MEDICAMENTO'),
  (7,  'APE',               'MEDICAMENTO'),
  (8,  'CONTROLADO',        'MEDICAMENTO'),
  (9,  'PRÓXIMO A CADUCAR', 'MEDICAMENTO'),
  (10, 'PRORROGADO',        'MEDICAMENTO'),
  (11, 'EN TRÁMITE',        'AMBOS'),
  (12, 'MODIFICADO',        'MEDICAMENTO'),
  (13, 'REVOCADO',          'AMBOS'),
  (14, 'CANCELADO',         'AMBOS'),
  (15, 'DAÑADO',            'AMBOS'),
  (16, 'OBSOLETO',          'AMBOS'),
  (17, 'MANTENIMIENTO',     'AMBOS'),
  (18, 'OPERATIVO',         'AMBOS'),
  (19, 'DISPONIBLE',        'EQUIPO')
ON DUPLICATE KEY UPDATE F_Estatus = VALUES(F_Estatus), F_Aplica = VALUES(F_Aplica);

ALTER TABLE tb_lote
  ADD COLUMN IF NOT EXISTS F_IdEstatus INT NOT NULL DEFAULT 1 COMMENT 'tb_estatus_lote',
  ADD INDEX IF NOT EXISTS idx_lote_estatus (F_IdEstatus);

ALTER TABLE tb_compratemp
  ADD COLUMN IF NOT EXISTS F_IdEstatus INT NOT NULL DEFAULT 1 COMMENT 'tb_estatus_lote';

-- Lotes de equipos ya registrados: DISPONIBLE (solo los que siguen en VIGENTE, para no pisar cambios).
UPDATE tb_lote l
  JOIN (SELECT DISTINCT a.F_ClaPro, a.F_ClaLot
          FROM tb_equipo e JOIN tb_lote a ON a.F_IdLote = e.F_IdLoteAlta) q
    ON q.F_ClaPro = l.F_ClaPro AND q.F_ClaLot = l.F_ClaLot
   SET l.F_IdEstatus = 19
 WHERE l.F_IdEstatus = 1;

-- Llave al catálogo (después de llenar el catálogo y los equipos).
SET @fk := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
             WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_lote' AND CONSTRAINT_NAME = 'fk_lote_estatus');
SET @sql := IF(@fk = 0, 'ALTER TABLE tb_lote ADD CONSTRAINT fk_lote_estatus FOREIGN KEY (F_IdEstatus) REFERENCES tb_estatus_lote (F_IdEstatus) ON UPDATE CASCADE ON DELETE RESTRICT', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- Comprobación
SELECT e.F_IdEstatus, e.F_Estatus, e.F_Aplica, COUNT(l.F_IdLote) AS lotes
  FROM tb_estatus_lote e LEFT JOIN tb_lote l ON l.F_IdEstatus = e.F_IdEstatus
 GROUP BY e.F_IdEstatus ORDER BY e.F_IdEstatus;
