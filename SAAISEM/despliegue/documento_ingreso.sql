-- PDF de la remisión o factura del ingreso (01/12/2026). En la Entrada automática, "Ingresar OC" exige que cada remisión
-- capturada tenga su remisión o factura escaneada en PDF. Usa la estructura de las cartas del proveedor
-- (tb_carta_proveedor, servlet /CartasProveedor): dos tipos más, REMISION y FACTURA, ligados por OC + remisión + proveedor.
-- El PDF se guarda en CARTAS_DIR (por omisión C:/Proyecto sialss) en remisiones/ o facturas/.
-- Requiere cartas_proveedor.sql. Repetible. Reversa: documento_ingreso_reversa.sql.
SET NAMES utf8mb4;

ALTER TABLE tb_carta_proveedor
  MODIFY F_Tipo ENUM('VICIOS_OCULTOS','CANJE','REMISION','FACTURA') NOT NULL
  COMMENT 'VICIOS_OCULTOS y CANJE: cartas opcionales; REMISION y FACTURA: PDF del documento del ingreso (obligatorio para Ingresar OC)';

-- La clave del insumo solo es obligatoria en la carta canje (antes: todo lo que no fuera VICIOS_OCULTOS).
ALTER TABLE tb_carta_proveedor DROP CONSTRAINT IF EXISTS chk_carta_canje_clave;
ALTER TABLE tb_carta_proveedor ADD CONSTRAINT chk_carta_canje_clave CHECK (F_Tipo <> 'CANJE' OR F_ClaPro IS NOT NULL);

SELECT COLUMN_TYPE FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_carta_proveedor' AND COLUMN_NAME = 'F_Tipo';
