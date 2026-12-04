-- Registro sanitario opcional en la Entrada manual y la Entrada automática (04/12/2026).
-- Producción ya tiene tb_registro_sanitario (con F_RegSanitario y F_PrincipioActivo) y tb_registro_medicamento, vacías
-- y sin uso: se reutilizan y no se repiten esos datos. Se crean solo si no existen (estructura igual a producción).
-- Se agregan las columnas que faltan (denominación distintiva y genérica, complemento, fabricante, tipo de medicamento,
-- titular del registro) y la tabla tb_registro_sanitario_compra, que liga el registro con la entrada (OC, remisión,
-- clave, lote) sin tocar tb_compra ni tb_compratemp. Repetible. Reversa: registro_sanitario_reversa.sql.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_registro_sanitario (
  F_RegId int(11) NOT NULL AUTO_INCREMENT,
  F_LabId int(11) DEFAULT NULL,
  F_RegSanitario varchar(45) DEFAULT NULL,
  F_RegFile varchar(255) DEFAULT NULL,
  F_Vigencia date DEFAULT NULL,
  F_Prorroga varchar(45) DEFAULT NULL,
  F_Estatus int(11) DEFAULT NULL,
  F_InfoAdicional varchar(255) DEFAULT NULL,
  F_Descripcion varchar(255) DEFAULT NULL,
  F_PrincipioActivo varchar(45) DEFAULT NULL,
  PRIMARY KEY (F_RegId) USING BTREE,
  KEY FK_Lab_idx (F_LabId) USING BTREE,
  CONSTRAINT FK_Lab FOREIGN KEY (F_LabId) REFERENCES tb_proveedor (F_ClaProve) ON DELETE NO ACTION ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS tb_registro_medicamento (
  F_RegMedId int(11) NOT NULL AUTO_INCREMENT,
  F_RegId int(11) DEFAULT NULL,
  F_Marca int(11) DEFAULT NULL,
  F_MedId varchar(20) DEFAULT NULL,
  PRIMARY KEY (F_RegMedId) USING BTREE,
  KEY FK_Registro_idx (F_RegId) USING BTREE,
  KEY FK_Marca_idx (F_Marca) USING BTREE,
  KEY FK_Med_idx (F_MedId) USING BTREE,
  CONSTRAINT FK_Marca FOREIGN KEY (F_Marca) REFERENCES tb_marca (F_ClaMar) ON DELETE NO ACTION ON UPDATE NO ACTION,
  CONSTRAINT FK_Med FOREIGN KEY (F_MedId) REFERENCES tb_medica (F_ClaPro) ON DELETE NO ACTION ON UPDATE NO ACTION,
  CONSTRAINT FK_Registro FOREIGN KEY (F_RegId) REFERENCES tb_registro_sanitario (F_RegId) ON DELETE NO ACTION ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

ALTER TABLE tb_registro_sanitario
  ADD COLUMN IF NOT EXISTS F_DenDistintiva varchar(150) DEFAULT NULL AFTER F_RegSanitario,
  ADD COLUMN IF NOT EXISTS F_DenGenerica varchar(150) DEFAULT NULL AFTER F_DenDistintiva,
  ADD COLUMN IF NOT EXISTS F_Complemento varchar(255) DEFAULT NULL AFTER F_DenGenerica,
  ADD COLUMN IF NOT EXISTS F_Fabricante varchar(150) DEFAULT NULL AFTER F_PrincipioActivo,
  ADD COLUMN IF NOT EXISTS F_TipoMedicamento varchar(60) DEFAULT NULL AFTER F_Fabricante,
  ADD COLUMN IF NOT EXISTS F_Titular varchar(150) DEFAULT NULL AFTER F_TipoMedicamento,
  ADD INDEX IF NOT EXISTS idx_regsan_numero (F_RegSanitario);

CREATE TABLE IF NOT EXISTS tb_registro_sanitario_compra (
  F_Id int(11) NOT NULL AUTO_INCREMENT,
  F_RegId int(11) NOT NULL,
  F_IdCom int(11) DEFAULT NULL COMMENT 'tb_compratemp.F_IdCom al capturar',
  F_OrdCom varchar(40) DEFAULT NULL,
  F_FolRemi varchar(40) DEFAULT NULL,
  F_ClaPro varchar(20) DEFAULT NULL,
  F_Lote varchar(30) DEFAULT NULL,
  F_Marca int(11) DEFAULT NULL,
  F_Provee int(11) DEFAULT NULL,
  F_Usuario varchar(30) DEFAULT NULL,
  F_Fecha datetime NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (F_Id),
  KEY idx_regsan_compra_reg (F_RegId),
  KEY idx_regsan_compra_entrada (F_OrdCom, F_FolRemi, F_ClaPro, F_Lote),
  KEY idx_regsan_compra_idcom (F_IdCom),
  CONSTRAINT fk_regsan_compra_reg FOREIGN KEY (F_RegId) REFERENCES tb_registro_sanitario (F_RegId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

SELECT (SELECT COUNT(*) FROM tb_registro_sanitario) AS registros,
       (SELECT COUNT(*) FROM tb_registro_sanitario_compra) AS entradas_ligadas;
