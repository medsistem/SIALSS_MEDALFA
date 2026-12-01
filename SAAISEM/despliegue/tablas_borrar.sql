-- Limpieza de tablas sin uso (30/11/2026). Repetible (IF EXISTS / IF NOT EXISTS). Reversa: tablas_borrar_reversa.sql
-- Ejecutar sobre la base sialss_mdf DESPUÉS de desplegar el código de esta misma entrega.
--
-- Qué hace:
--   1. Agrega a tb_pedido_sialss las columnas del cierre manual de OC (F_Cerrada, F_UsuCierre, F_FecCierre)
--      que reemplazan a la tabla estatus_compras, y pasa a ellas los cierres que hubiera (hoy está vacía).
--   2. Cambia la vista v_facturacion (Consulta Movimientos de Compras) para que ya no lea tb_claves_excluidas
--      (vacía: el resultado no cambia) y quita la vista vw_apartado (solo leía tb_apartado; ningún módulo la usa).
--   3. Renombra tb_abastoweb a tb_abastos (conserva sus renglones y su trigger update_status).
--   4. Borra 25 tablas sin uso. Las que tenían datos de configuración quedaron como constantes en el código:
--        tb_ubicadevfactura (2)    -> Develuciones.UbicacionesDevolucion
--        ubicaciones_excluidas (1) -> com.gnk.impl.UbicacionesNoMostrar.EXCLUIDAS ('NUEVA')
--        tb_ubicanomostrar (1)     -> com.gnk.impl.UbicacionesNoMostrar.NO_MOSTRAR
--      tb_cooris (3) y tb_pzcaja (69) tienen datos que ningún módulo lee; quedan solo en el respaldo.
--      tb_abastos_incidencia, tb_cajasmarbete, tb_juristemp, tb_munistemp y tb_nofacturar no existen: solo se
--      protegen con IF EXISTS.
--
-- REQUISITO: respaldar antes las tablas y vistas que se tocan (estructura y datos). Ejemplo (pide la contraseña):
--   mysqldump -h 127.0.0.1 -P 3306 -u USUARIO -p --single-transaction --skip-triggers --no-tablespaces sialss_mdf estatus_compras tb_apartado tb_cargacaducos tb_cargainventario tb_cargaocisem tb_cargareqcompra tb_cbmedica tb_claves_excluidas tb_cooris tb_imprepcon tb_imprepreq tb_locais tb_mediis tb_prodprov tb_prodprov2017 tb_pzcaja tb_pzxcaja tb_redfriaimp tb_ubicadevfactura tb_ubicanomostrar tb_uniatnexclu tb_unidis ubicaciones_excluidas usuarios usuarios_reporteador vw_apartado v_facturacion > respaldo_tablas_borrar.sql
--   (tb_abastoweb no se borra, solo se renombra; si se quiere respaldar también: agregar tb_abastoweb sin --skip-triggers.)

SET @fk_previo := @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. Cierre manual de OC en tb_pedido_sialss ------------------------------------------------------------
ALTER TABLE tb_pedido_sialss
  ADD COLUMN IF NOT EXISTS F_Cerrada TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'OC cerrada a mano (Cerrar OC Manual)',
  ADD COLUMN IF NOT EXISTS F_UsuCierre INT NULL COMMENT 'tb_usuarios.F_IdUsu de quien cerró la OC',
  ADD COLUMN IF NOT EXISTS F_FecCierre DATETIME NULL COMMENT 'Fecha y hora del cierre manual';

-- Pasa los cierres de estatus_compras (si la tabla todavía existe) a las columnas nuevas.
SET @hay := (SELECT COUNT(*) FROM information_schema.TABLES
              WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'estatus_compras');
SET @sql := IF(@hay > 0,
  'UPDATE tb_pedido_sialss p
     JOIN (SELECT no_orden_compra, MAX(usuario_cierre) AS usuario, MAX(fecha_cerrado) AS fecha
             FROM estatus_compras WHERE estatus = ''CERRADO'' GROUP BY no_orden_compra) e
       ON e.no_orden_compra = p.F_NoCompra
      SET p.F_Cerrada = 1, p.F_UsuCierre = e.usuario, p.F_FecCierre = e.fecha',
  'DO 0');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

-- 2. Vistas que leían tablas que se borran -------------------------------------------------------------
CREATE OR REPLACE ALGORITHM=UNDEFINED SQL SECURITY DEFINER VIEW v_facturacion AS
SELECT f.F_FecEnt AS FecEnt, f.F_ClaDoc AS folio, f.F_ClaCli AS Clave_Unidad, u.F_NomCli AS Unidad,
       f.F_ClaPro AS clave, md.F_ClaProSS AS F_ClaProSS, md.F_DesPro AS F_DesPro, l.F_ClaLot AS lote,
       l.F_FecCad AS caducidad, SUM(f.F_CantSur) AS surtido, o.F_DesOri AS F_DesOri,
       md.F_NomGen AS Nombre_Generico, md.F_PrePro AS `Presentación`, 'Salida por facturación' AS concepto,
       l.F_Origen AS origen
  FROM tb_factura f
  JOIN tb_uniatn u ON f.F_ClaCli = u.F_ClaCli
  JOIN tb_medica md ON f.F_ClaPro = md.F_ClaPro
  JOIN tb_lote l ON f.F_Lote = l.F_FolLot AND f.F_ClaPro = l.F_ClaPro AND f.F_Ubicacion = l.F_Ubica
  JOIN tb_origen o ON l.F_Origen = o.F_ClaOri
  JOIN tb_proyectos p ON l.F_Proyecto = p.F_Id
 WHERE f.F_StsFact = 'A' AND f.F_CantSur > 0
 GROUP BY f.F_ClaCli, f.F_ClaPro, f.F_FecEnt, f.F_ClaDoc, l.F_Proyecto, f.F_Lote, l.F_Origen
 ORDER BY f.F_FecEnt, f.F_ClaDoc, f.F_ClaPro;

DROP VIEW IF EXISTS vw_apartado;

-- 3. tb_abastoweb -> tb_abastos (solo si existe la primera y no la segunda) -----------------------------
SET @vieja := (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastoweb');
SET @nueva := (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastos');
SET @sql := IF(@vieja > 0 AND @nueva = 0, 'RENAME TABLE tb_abastoweb TO tb_abastos', 'DO 0');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

-- 4. Tablas sin uso ------------------------------------------------------------------------------------
-- (La llave fk_estatus_compra_tb_usuario se va con su tabla; FOREIGN_KEY_CHECKS = 0 permite el orden.)
DROP TABLE IF EXISTS estatus_compras;
DROP TABLE IF EXISTS tb_apartado;
DROP TABLE IF EXISTS tb_cargacaducos;
DROP TABLE IF EXISTS tb_cargainventario;
DROP TABLE IF EXISTS tb_cargaocisem;
DROP TABLE IF EXISTS tb_cargareqcompra;
DROP TABLE IF EXISTS tb_cbmedica;
DROP TABLE IF EXISTS tb_claves_excluidas;
DROP TABLE IF EXISTS tb_unidis;
DROP TABLE IF EXISTS tb_cooris;
DROP TABLE IF EXISTS tb_locais;
DROP TABLE IF EXISTS tb_mediis;
DROP TABLE IF EXISTS tb_imprepcon;
DROP TABLE IF EXISTS tb_imprepreq;
DROP TABLE IF EXISTS tb_prodprov;
DROP TABLE IF EXISTS tb_prodprov2017;
DROP TABLE IF EXISTS tb_pzcaja;
DROP TABLE IF EXISTS tb_pzxcaja;
DROP TABLE IF EXISTS tb_redfriaimp;
DROP TABLE IF EXISTS tb_ubicadevfactura;
DROP TABLE IF EXISTS tb_ubicanomostrar;
DROP TABLE IF EXISTS tb_uniatnexclu;
DROP TABLE IF EXISTS ubicaciones_excluidas;
DROP TABLE IF EXISTS usuarios;
DROP TABLE IF EXISTS usuarios_reporteador;
-- No existen en la base; se dejan por si aparecen en otra copia.
DROP TABLE IF EXISTS tb_abastos_incidencia;
DROP TABLE IF EXISTS tb_cajasmarbete;
DROP TABLE IF EXISTS tb_juristemp;
DROP TABLE IF EXISTS tb_munistemp;
DROP TABLE IF EXISTS tb_nofacturar;

SET FOREIGN_KEY_CHECKS = @fk_previo;

-- Comprobación: debe salir 0 en "quedan" y 1 en tb_abastos.
SELECT
  (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN
    ('estatus_compras','tb_apartado','tb_cargacaducos','tb_cargainventario','tb_cargaocisem','tb_cargareqcompra',
     'tb_cbmedica','tb_claves_excluidas','tb_cooris','tb_imprepcon','tb_imprepreq','tb_locais','tb_mediis',
     'tb_prodprov','tb_prodprov2017','tb_pzcaja','tb_pzxcaja','tb_redfriaimp','tb_ubicadevfactura',
     'tb_ubicanomostrar','tb_uniatnexclu','tb_unidis','ubicaciones_excluidas','usuarios','usuarios_reporteador',
     'tb_abastoweb','vw_apartado')) AS quedan,
  (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastos') AS tb_abastos,
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_pedido_sialss'
      AND COLUMN_NAME IN ('F_Cerrada','F_UsuCierre','F_FecCierre')) AS columnas_cierre_oc;
