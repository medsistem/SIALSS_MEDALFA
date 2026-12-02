-- Tipo de remisión en el "Parámetro Facturación" del usuario (01/12/2026). Repetible.
-- Reversa: tipo_remision_reversa.sql.
--
-- tb_parametrousuario.F_TipoRemision: NORMAL (por defecto), CADUCADOS, PROXIMOS o DESTRUCCION. La facturación
-- automática y la manual solo remisionan los lotes que cumplen la regla (clase mx.medalfa.sialss.facturacion.ReglaRemision):
--   NORMAL       caducidad mayor a 3 meses a partir de hoy
--   CADUCADOS    caducidad hasta 7 días a partir de hoy (incluye los ya caducados)
--   PROXIMOS     caducidad entre 1 día y 3 meses a partir de hoy
--   DESTRUCCION  sin rango de fecha; solo lotes en una ubicación con estatus DESTRUCCION
-- En NORMAL, CADUCADOS y PROXIMOS nunca se toman lotes de una ubicación de destrucción.

ALTER TABLE tb_parametrousuario
  ADD COLUMN IF NOT EXISTS F_TipoRemision ENUM('NORMAL','CADUCADOS','PROXIMOS','DESTRUCCION') NOT NULL DEFAULT 'NORMAL'
      COMMENT 'Tipo de remisión: lotes que se remisionan (ReglaRemision)' AFTER F_Proyecto;

-- Estatus de ubicación "DESTRUCCION" (tb_ubica.Estatus → tb_ubicasts). La tabla no es autoincremental.
INSERT INTO tb_ubicasts (Id_Sts_ubica, Desc_Sts)
SELECT x.id, 'DESTRUCCION' FROM (SELECT IFNULL(MAX(Id_Sts_ubica), 0) + 1 AS id FROM tb_ubicasts) x
 WHERE NOT EXISTS (SELECT 1 FROM tb_ubicasts WHERE Desc_Sts = 'DESTRUCCION');

-- Para marcar una ubicación como de destrucción (ejemplo, cambiar la ubicación):
--   UPDATE tb_ubica SET Estatus = (SELECT Id_Sts_ubica FROM tb_ubicasts WHERE Desc_Sts = 'DESTRUCCION')
--    WHERE F_ClaUbi = 'DESTRUCCION';

-- Comprobación
SELECT F_TipoRemision, COUNT(*) AS usuarios FROM tb_parametrousuario GROUP BY F_TipoRemision;
SELECT s.Id_Sts_ubica, s.Desc_Sts, COUNT(u.F_ClaUbi) AS ubicaciones
  FROM tb_ubicasts s LEFT JOIN tb_ubica u ON u.Estatus = s.Id_Sts_ubica
 WHERE s.Desc_Sts = 'DESTRUCCION' GROUP BY s.Id_Sts_ubica;
