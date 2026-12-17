-- Reglas por proyecto (16/12/2026): caducidad mínima al recibir, con y sin carta canje. Repetible.
-- Se capturan en Almacén › CONFIGURACIÓN › Reglas por Proyecto (menu_reglas_proyecto.sql). Este script no pone ninguna:
-- un proyecto sin renglón, o con F_MesesRecibo vacío, se comporta como antes.
-- Requiere cartas_proveedor.sql. Reversa: proyecto_reglas_reversa.sql.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_proyecto_regla (
  F_IdProyecto INT(2) NOT NULL COMMENT 'tb_proyectos.F_Id',
  F_MesesRecibo TINYINT UNSIGNED NULL COMMENT 'meses mínimos de caducidad al recibir; NULL = sin regla',
  F_MesesReciboCanje TINYINT UNSIGNED NULL COMMENT 'meses mínimos con carta canje del lote; NULL = no se acepta menos',
  F_Usuario VARCHAR(60) NOT NULL COMMENT 'último que la cambió',
  F_Fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (F_IdProyecto),
  CONSTRAINT fk_proyecto_regla FOREIGN KEY (F_IdProyecto) REFERENCES tb_proyectos (F_Id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT chk_regla_canje CHECK (F_MesesReciboCanje IS NULL OR (F_MesesRecibo IS NOT NULL AND F_MesesReciboCanje < F_MesesRecibo))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='Reglas de cada proyecto (caducidad mínima al recibir)';

SELECT p.F_Id, p.F_DesProy, r.F_MesesRecibo, r.F_MesesReciboCanje
  FROM tb_proyectos p LEFT JOIN tb_proyecto_regla r ON r.F_IdProyecto = p.F_Id ORDER BY p.F_Id;
