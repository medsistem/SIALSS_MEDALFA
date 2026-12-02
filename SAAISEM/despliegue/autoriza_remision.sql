-- Entrada manual: autorización con PIN cuando la remisión ya se ingresó o el proveedor no es el de la OC
-- (01/12/2026; como "Validar OC" de SIALSS IMSS, pero con el PIN cifrado de tb_usuarios). Repetible.
-- Reversa: autoriza_remision_reversa.sql.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_autoriza_remision (
  F_Id INT NOT NULL AUTO_INCREMENT,
  F_OrdCom VARCHAR(40) NOT NULL,
  F_FolRemi VARCHAR(40) NOT NULL,
  F_Provee VARCHAR(20) NOT NULL,
  F_Motivo VARCHAR(30) NOT NULL COMMENT 'REMISION_REPETIDA, REMISION_OTRA_OC, PROVEEDOR_DISTINTO',
  F_IdAutoriza INT NOT NULL COMMENT 'tb_usuarios.F_IdUsu de quien autorizó con su PIN',
  F_Usuario VARCHAR(60) NOT NULL COMMENT 'quién capturaba',
  F_Fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (F_Id),
  KEY idx_autoriza_remision_oc (F_OrdCom, F_FolRemi)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='Autorizaciones con PIN de la entrada manual';

-- Búsqueda por remisión en tb_compra (la validación consulta por OC o por remisión).
ALTER TABLE tb_compra ADD INDEX IF NOT EXISTS idx_compra_folremi (F_FolRemi);

SELECT COUNT(*) AS autorizaciones FROM tb_autoriza_remision;
