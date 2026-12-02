-- Cartas del proveedor en la entrada manual y automática (01/12/2026), opcionales si el proveedor las trae:
--   * VICIOS_OCULTOS: carta garantía contra defectos de fabricación y/o vicios ocultos (vigencia);
--   * CANJE: carta canje / compromiso de reposición por caducidad (clave, lote, caducidad, plazo en días hábiles).
-- Se ligan al ingreso por orden de compra + remisión + proveedor (como tb_compratemp / tb_compra: F_OrdCom, F_FolRemi,
-- F_Provee), y la carta canje además por clave y lote. El PDF escaneado se guarda en disco (CARTAS_DIR del .env,
-- por omisión C:/Proyecto sialss) en cartas_canje/ o cartas_vicios_ocultos/; aquí solo la ruta relativa.
-- Repetible. Reversa: cartas_proveedor_reversa.sql.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_carta_proveedor (
  F_IdCarta INT NOT NULL AUTO_INCREMENT,
  F_Tipo ENUM('VICIOS_OCULTOS','CANJE') NOT NULL,
  F_OrdCom VARCHAR(40) NOT NULL COMMENT 'orden de compra del ingreso',
  F_FolRemi VARCHAR(40) NOT NULL COMMENT 'remisión del ingreso',
  F_Provee VARCHAR(20) NOT NULL COMMENT 'tb_proveedor.F_ClaProve',
  F_ClaPro VARCHAR(30) NULL COMMENT 'carta canje: clave del insumo',
  F_Lote VARCHAR(60) NULL COMMENT 'carta canje: lote',
  F_FecCad DATE NULL COMMENT 'carta canje: caducidad del lote',
  F_Folio VARCHAR(60) NULL COMMENT 'número o folio de la carta',
  F_FecEmision DATE NULL,
  F_VigenciaHasta DATE NULL COMMENT 'vicios ocultos: hasta cuándo responde el proveedor',
  F_PlazoDias INT NULL COMMENT 'carta canje: días hábiles para hacer el canje',
  F_SinCosto TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'carta canje: el canje no genera costo',
  F_Firmante VARCHAR(150) NULL COMMENT 'representante legal o quien firma',
  F_Observaciones VARCHAR(500) NULL,
  F_Archivo VARCHAR(300) NULL COMMENT 'ruta relativa a CARTAS_DIR del PDF escaneado',
  F_NombreOriginal VARCHAR(200) NULL,
  F_Usuario VARCHAR(60) NOT NULL,
  F_FecAlta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  F_Activa TINYINT(1) NOT NULL DEFAULT 1 COMMENT '0 = eliminada (se conserva el registro)',
  PRIMARY KEY (F_IdCarta),
  KEY idx_carta_ingreso (F_OrdCom, F_FolRemi, F_Provee),
  KEY idx_carta_clave_lote (F_ClaPro, F_Lote),
  CONSTRAINT chk_carta_canje_clave CHECK (F_Tipo = 'VICIOS_OCULTOS' OR F_ClaPro IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='Cartas de vicios ocultos y carta canje de las entradas';

SELECT F_Tipo, COUNT(*) AS cartas FROM tb_carta_proveedor GROUP BY F_Tipo;
