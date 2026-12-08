-- Document   : inventario_fisico.sql
-- Created on : 08/12/2026
-- Author     : sistemas_cedis
-- Updated on : 08/12/2026
--
-- Inventario físico y cíclico (Almacén › INVENTARIO: Planeación de Inventarios, Captura de Conteo, Revisión y Ajuste
-- de Inventario, Reporte de Exactitud). Clases: mx.medalfa.sialss.inventario.fisico.
--   tb_inv_fisico        un inventario (total o cíclico), su criterio, tolerancia y estatus (ABIERTO, AJUSTADO, CANCELADO)
--   tb_inv_fisico_ubica  ubicaciones a contar, contador asignado, ronda (1 = primer conteo, 2 = segundo) y estatus
--   tb_inv_fisico_lote   existencia congelada al crear el inventario (F_ExiSistema), conteos 1 y 2 y el ajuste aplicado
-- Permiso INV_AUTORIZA_AJUSTE en tb_permiso: solo quien lo tiene en tb_permiso_usuario autoriza los ajustes.
-- Requiere permisos_usuario.sql (tb_permiso, tb_permiso_usuario) y permiso CREATE. Repetible.
-- Reversa: inventario_fisico_reversa.sql.
-- Para dar el permiso de autorizar ajustes:
--   INSERT INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta) VALUES ('<usuario>', 'INV_AUTORIZA_AJUSTE', '<quien>')
--     ON DUPLICATE KEY UPDATE F_Activo = 1;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_inv_fisico (
    F_IdInv       INT          NOT NULL AUTO_INCREMENT,
    F_Tipo        VARCHAR(10)  NOT NULL COMMENT 'TOTAL o CICLICO',
    F_Criterio    VARCHAR(12)  NOT NULL COMMENT 'TODO, UBICACION, CLAVE, ABC o AZAR',
    F_Filtro      VARCHAR(500) NOT NULL DEFAULT '',
    F_Proyecto    INT          NULL,
    F_Descripcion VARCHAR(150) NOT NULL,
    F_FecProg     DATE         NOT NULL,
    F_Tolerancia  INT          NOT NULL DEFAULT 0 COMMENT 'piezas de diferencia sin segundo conteo',
    F_Estatus     VARCHAR(12)  NOT NULL DEFAULT 'ABIERTO' COMMENT 'ABIERTO, AJUSTADO o CANCELADO',
    F_UsuAlta     VARCHAR(60)  NOT NULL,
    F_FecAlta     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    F_UsuCierre   VARCHAR(60)  NULL,
    F_FecCierre   DATETIME     NULL,
    F_Documento   INT          NULL COMMENT 'tb_movinv.F_DocMov de los ajustes',
    F_Motivo      VARCHAR(200) NULL,
    PRIMARY KEY (F_IdInv),
    KEY idx_inv_fisico_estatus (F_Estatus)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb3;

CREATE TABLE IF NOT EXISTS tb_inv_fisico_ubica (
    F_IdInv     INT         NOT NULL,
    F_ClaUbi    VARCHAR(40) NOT NULL,
    F_Contador  VARCHAR(60) NULL COMMENT 'F_Usu asignado; NULL = cualquiera',
    F_Ronda     TINYINT     NOT NULL DEFAULT 1,
    F_Estatus   VARCHAR(10) NOT NULL DEFAULT 'PENDIENTE' COMMENT 'PENDIENTE o CONTADA',
    F_UsuConteo VARCHAR(60) NULL COMMENT 'quien hizo el primer conteo',
    F_FecConteo DATETIME    NULL,
    PRIMARY KEY (F_IdInv, F_ClaUbi),
    KEY idx_inv_fisico_ubica_ubi (F_ClaUbi),
    CONSTRAINT fk_inv_fisico_ubica_inv FOREIGN KEY (F_IdInv) REFERENCES tb_inv_fisico (F_IdInv)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb3;

CREATE TABLE IF NOT EXISTS tb_inv_fisico_lote (
    F_IdRen      INT          NOT NULL AUTO_INCREMENT,
    F_IdInv      INT          NOT NULL,
    F_ClaUbi     VARCHAR(40)  NOT NULL,
    F_IdLote     INT          NULL COMMENT 'tb_lote del sistema; NULL si se encontró y no había renglón en la ubicación',
    F_ClaPro     VARCHAR(30)  NOT NULL,
    F_ClaLot     VARCHAR(150) NOT NULL,
    F_FecCad     DATE         NOT NULL,
    F_FolLot     INT          NOT NULL,
    F_Proyecto   INT          NOT NULL,
    F_ExiSistema INT          NOT NULL DEFAULT 0,
    F_Encontrado TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '1 = contado sin existencia en el sistema en esa ubicación',
    F_Conteo1    INT          NULL,
    F_UsuConteo1 VARCHAR(60)  NULL,
    F_FecConteo1 DATETIME     NULL,
    F_Conteo2    INT          NULL,
    F_UsuConteo2 VARCHAR(60)  NULL,
    F_FecConteo2 DATETIME     NULL,
    F_Ajuste     INT          NULL COMMENT 'piezas ajustadas (+ entrada 13, - salida 68)',
    PRIMARY KEY (F_IdRen),
    KEY idx_inv_fisico_lote_inv (F_IdInv, F_ClaUbi),
    KEY idx_inv_fisico_lote_lote (F_IdLote),
    KEY idx_inv_fisico_lote_clave (F_ClaPro),
    CONSTRAINT fk_inv_fisico_lote_inv FOREIGN KEY (F_IdInv) REFERENCES tb_inv_fisico (F_IdInv)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb3;

INSERT INTO tb_permiso (F_Permiso, F_Descripcion) VALUES
    ('INV_AUTORIZA_AJUSTE', 'Inventario físico: autorizar los ajustes de entrada y salida del inventario')
ON DUPLICATE KEY UPDATE F_Descripcion = VALUES(F_Descripcion);

SELECT 'tb_inv_fisico' tabla, COUNT(*) renglones FROM tb_inv_fisico
UNION ALL SELECT 'tb_inv_fisico_ubica', COUNT(*) FROM tb_inv_fisico_ubica
UNION ALL SELECT 'tb_inv_fisico_lote', COUNT(*) FROM tb_inv_fisico_lote
UNION ALL SELECT CONCAT('permiso ', F_Permiso), F_Activo FROM tb_permiso WHERE F_Permiso = 'INV_AUTORIZA_AJUSTE';
