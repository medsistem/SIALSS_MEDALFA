-- Reversa de documento_ingreso.sql: quita los tipos REMISION y FACTURA (borra sus registros; los PDF se conservan en
-- CARTAS_DIR/remisiones y CARTAS_DIR/facturas). Después, Ingresar OC deja de pedir el PDF solo si también se regresa el código.
SET NAMES utf8mb4;

DELETE FROM tb_carta_proveedor WHERE F_Tipo IN ('REMISION','FACTURA');
ALTER TABLE tb_carta_proveedor DROP CONSTRAINT IF EXISTS chk_carta_canje_clave;
ALTER TABLE tb_carta_proveedor
  MODIFY F_Tipo ENUM('VICIOS_OCULTOS','CANJE') NOT NULL;
ALTER TABLE tb_carta_proveedor ADD CONSTRAINT chk_carta_canje_clave CHECK (F_Tipo = 'VICIOS_OCULTOS' OR F_ClaPro IS NOT NULL);

SELECT COLUMN_TYPE FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_carta_proveedor' AND COLUMN_NAME = 'F_Tipo';
