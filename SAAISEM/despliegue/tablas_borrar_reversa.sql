-- Reversa de tablas_borrar.sql (30/11/2026). Repetible.
-- Ejecutar sobre la base sialss_mdf solo si se regresa también el código anterior.
--
-- Qué hace:
--   1. Renombra tb_abastos a tb_abastoweb (si existe tb_abastos y no tb_abastoweb); el trigger se va con ella.
--   2. Vuelve a crear VACÍAS las 25 tablas con su estructura original (tomada de la base real con SHOW CREATE TABLE),
--      y les pone los renglones de configuración que el código anterior necesita
--      (tb_ubicadevfactura, ubicaciones_excluidas, tb_ubicanomostrar).
--      Los datos completos (por ejemplo tb_cooris y tb_pzcaja) se recuperan del respaldo que pide tablas_borrar.sql:
--        mysql -h 127.0.0.1 -P 3306 -u USUARIO -p sialss_mdf < respaldo_tablas_borrar.sql
--   3. Vuelve a crear las vistas vw_apartado y v_facturacion como estaban.
--   4. Pasa los cierres manuales de OC de tb_pedido_sialss a estatus_compras y quita las columnas
--      F_Cerrada, F_UsuCierre y F_FecCierre.
-- Nota: estatus_compras apunta a tb_usuario (llave fk_estatus_compra_tb_usuario); con FOREIGN_KEY_CHECKS = 0 se crea
--       aunque tb_usuario ya no exista.

SET @fk_previo := @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. tb_abastos -> tb_abastoweb -------------------------------------------------------------------------
SET @vieja := (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastoweb');
SET @nueva := (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastos');
SET @sql := IF(@nueva > 0 AND @vieja = 0, 'RENAME TABLE tb_abastos TO tb_abastoweb', 'DO 0');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

-- 2. Tablas (estructura original, vacías) ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `estatus_compras` (
  `id` int(10) NOT NULL AUTO_INCREMENT,
  `no_orden_compra` varchar(255) NOT NULL,
  `estatus` enum('ABIERTO','CERRADO') NOT NULL,
  `fecha_cerrado` date DEFAULT NULL,
  `fecha_actualizacion` timestamp NULL DEFAULT current_timestamp(),
  `usuario_cierre` int(11) NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `fk_estatus_compra_tb_usuario` (`usuario_cierre`) USING BTREE,
  CONSTRAINT `fk_estatus_compra_tb_usuario` FOREIGN KEY (`usuario_cierre`) REFERENCES `tb_usuario` (`F_IdUsu`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_apartado` (
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  `F_IdLote` int(11) NOT NULL,
  `F_Cant` int(11) NOT NULL,
  `F_IdFactura` int(11) NOT NULL,
  `F_Status` int(2) DEFAULT NULL,
  PRIMARY KEY (`F_Id`) USING BTREE,
  KEY `factura_idx` (`F_IdFactura`) USING BTREE,
  KEY `lote_idx` (`F_IdLote`) USING BTREE,
  CONSTRAINT `factura` FOREIGN KEY (`F_IdFactura`) REFERENCES `tb_factura` (`F_IdFact`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `lote` FOREIGN KEY (`F_IdLote`) REFERENCES `tb_lote` (`F_IdLote`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_cargacaducos` (
  `F_IdUnidad` varchar(255) NOT NULL,
  `F_Clave` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  `F_Lote` varchar(255) NOT NULL,
  `F_Caducidad` varchar(20) NOT NULL,
  `F_Cant` varchar(255) NOT NULL,
  `F_Usu` varchar(50) NOT NULL,
  `F_Proyecto` int(2) NOT NULL,
  `F_ProblemaClave` int(2) NOT NULL,
  `F_ProblemaUnidad` int(2) NOT NULL,
  `F_ProblemaProyecto` int(2) NOT NULL,
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_Id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;

CREATE TABLE IF NOT EXISTS `tb_cargainventario` (
  `F_ClaPro` varchar(50) NOT NULL,
  `F_ClaLot` varchar(50) NOT NULL,
  `F_FecCad` date NOT NULL,
  `F_Ubica` varchar(50) NOT NULL,
  `F_Cantidad` int(11) NOT NULL,
  `F_User` varchar(50) NOT NULL,
  `F_ValCla` int(2) NOT NULL,
  `F_ValUbi` int(2) NOT NULL,
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_Id`) USING BTREE,
  KEY `FK_Clave` (`F_ClaPro`) USING BTREE,
  KEY `FK_Ubic` (`F_Ubica`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_cargaocisem` (
  `F_Proveedor` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  `F_NombreProvee` text NOT NULL,
  `F_Clave` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  `F_Clavess` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  `F_Cant` varchar(255) NOT NULL,
  `F_Usu` varchar(50) NOT NULL,
  `F_Proyecto` int(2) NOT NULL,
  `F_FecCap` date NOT NULL,
  `F_FecEnt` date NOT NULL,
  `F_Evento` text NOT NULL,
  `F_Zona` varchar(100) NOT NULL,
  `F_Tipo` varchar(50) NOT NULL,
  `F_NoOc` varchar(255) NOT NULL,
  `F_ProblemaClave` int(2) NOT NULL,
  `F_ProblemaProvee` int(2) NOT NULL,
  `F_ProblemaProyecto` int(2) NOT NULL,
  `F_ProblemaLP` int(2) NOT NULL,
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_Id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;

CREATE TABLE IF NOT EXISTS `tb_cargareqcompra` (
  `F_ClaUni` varchar(10) NOT NULL,
  `F_ClaPro` varchar(20) NOT NULL,
  `F_CajasReq` int(11) NOT NULL,
  `F_PiezasReq` int(11) NOT NULL,
  `F_FecCarg` date NOT NULL,
  `F_IdReq` int(11) NOT NULL AUTO_INCREMENT,
  `F_Status` int(11) NOT NULL DEFAULT 0,
  `F_Fecha` date NOT NULL,
  `F_Solicitado` int(11) NOT NULL,
  `F_User` varchar(30) NOT NULL,
  `F_ProblemaUnidad` int(11) NOT NULL,
  `F_ProblemaProducto` int(11) NOT NULL,
  PRIMARY KEY (`F_IdReq`) USING BTREE,
  KEY `FK_UniReq` (`F_ClaUni`) USING BTREE,
  KEY `FK_ProReq` (`F_ClaPro`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_cbmedica` (
  `F_IdCb` int(11) NOT NULL AUTO_INCREMENT,
  `F_Folio` int(11) NOT NULL,
  `F_Cb` varchar(50) NOT NULL,
  PRIMARY KEY (`F_IdCb`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_claves_excluidas` (
  `id_clave_excluida` int(2) NOT NULL AUTO_INCREMENT,
  `F_ClaPro` varchar(20) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  PRIMARY KEY (`id_clave_excluida`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;

CREATE TABLE IF NOT EXISTS `tb_cooris` (
  `F_ClaCooIS` varchar(3) NOT NULL,
  `F_DesCooIS` varchar(50) NOT NULL,
  `F_JurCooIS` varchar(60) NOT NULL,
  PRIMARY KEY (`F_ClaCooIS`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_imprepcon` (
  `F_CveArt` varchar(20) NOT NULL,
  `F_DesGen` varchar(255) NOT NULL,
  `F_CanReq` int(11) NOT NULL,
  `F_CanSur` int(11) NOT NULL,
  `F_CosMed` double(11,2) NOT NULL,
  `F_CosServ` double(11,2) NOT NULL,
  `F_Iva` double(11,2) NOT NULL,
  `F_CosUni` double(11,2) NOT NULL,
  `F_Total` double(11,2) NOT NULL,
  `F_ClaPro` varchar(20) NOT NULL,
  `F_DesPro` varchar(255) NOT NULL,
  `F_ClaLot` varchar(25) NOT NULL,
  `F_FecCad` varchar(10) NOT NULL,
  `F_ClaUbi` varchar(25) NOT NULL,
  `F_Sw` varchar(1) NOT NULL,
  `F_FecSur` varchar(10) NOT NULL,
  `F_Periodo` varchar(24) NOT NULL,
  `F_Secuenciales` varchar(20) NOT NULL,
  `F_FacAgr` varchar(15) NOT NULL,
  `F_Origen` int(11) NOT NULL,
  `F_Cobertura` int(11) NOT NULL,
  `F_ClaUni` varchar(15) NOT NULL,
  `F_TipMed` int(11) NOT NULL,
  `F_ClaGNKL` varchar(20) NOT NULL,
  `F_ClaSAP` varchar(20) NOT NULL,
  `F_DesUni` varchar(255) NOT NULL,
  `F_DesJur` varchar(200) NOT NULL,
  `F_DesMun` varchar(255) NOT NULL,
  `F_DesLoc` varchar(255) NOT NULL,
  `F_FolCon` varchar(100) NOT NULL,
  `F_Contrato` varchar(255) NOT NULL,
  `F_FactAgr` varchar(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_imprepreq` (
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  `F_Num` varchar(20) NOT NULL,
  `F_CveArt` varchar(20) NOT NULL,
  `F_DesGen` varchar(255) NOT NULL,
  `F_CanReq` int(11) NOT NULL,
  `F_CanSur` int(11) NOT NULL,
  `F_Dif` int(11) NOT NULL,
  `F_CosUni` double NOT NULL,
  `F_CosMed` double NOT NULL,
  `F_CosServ` double NOT NULL,
  `F_Iva` double NOT NULL,
  `F_Total` double NOT NULL,
  `F_DesUni` varchar(255) NOT NULL,
  `F_DesJur` varchar(200) NOT NULL,
  `F_DesMun` varchar(255) NOT NULL,
  `F_DesLoc` varchar(255) NOT NULL,
  `F_FolCon` varchar(100) NOT NULL,
  `F_Contrato` varchar(255) NOT NULL,
  `F_FactAgr` varchar(50) NOT NULL,
  PRIMARY KEY (`F_Id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_locais` (
  `F_ClaLocIS` int(6) NOT NULL,
  `F_DesLocIS` varchar(60) NOT NULL,
  `F_MunLocIS` int(5) NOT NULL,
  KEY `F_ClaLocIS` (`F_ClaLocIS`) USING BTREE,
  KEY `FK_MunLocal` (`F_MunLocIS`) USING BTREE,
  CONSTRAINT `FK_MunLocal` FOREIGN KEY (`F_MunLocIS`) REFERENCES `tb_muniis` (`F_ClaMunIS`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_mediis` (
  `F_ClaMedIs` varchar(20) NOT NULL,
  `F_DesMedIS` varchar(80) NOT NULL,
  PRIMARY KEY (`F_ClaMedIs`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_prodprov` (
  `F_ClaProve` int(11) NOT NULL,
  `F_Zona` varchar(50) CHARACTER SET latin1 COLLATE latin1_swedish_ci NOT NULL,
  `F_ClaPro` varchar(20) NOT NULL DEFAULT '',
  `F_CantMax` int(11) NOT NULL,
  `F_CantMin` int(11) NOT NULL,
  `F_Origen` int(11) NOT NULL DEFAULT 1,
  `F_Costo` float NOT NULL DEFAULT 0,
  `F_Proyecto` int(11) NOT NULL,
  `F_IdProdProv` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_IdProdProv`) USING BTREE,
  KEY `tb_prodprov_ibfk_1` (`F_ClaProve`) USING BTREE,
  KEY `FKClaProvee` (`F_ClaPro`) USING BTREE,
  KEY `proveedor_proyecto_producto` (`F_ClaProve`,`F_Proyecto`,`F_ClaPro`) USING BTREE,
  KEY `proveedor_origen_proyecto_clave` (`F_ClaProve`,`F_Origen`,`F_Proyecto`,`F_ClaPro`) USING BTREE,
  CONSTRAINT `FKClaProvee` FOREIGN KEY (`F_ClaPro`) REFERENCES `tb_medica` (`F_ClaPro`),
  CONSTRAINT `tb_prodprov_ibfk_1` FOREIGN KEY (`F_ClaProve`) REFERENCES `tb_proveedor` (`F_ClaProve`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_prodprov2017` (
  `F_ClaProve` int(11) DEFAULT NULL,
  `F_ClaPro` varchar(20) DEFAULT NULL,
  `F_CantMax` int(11) DEFAULT NULL,
  `F_CantMin` int(11) DEFAULT NULL,
  `F_IdProdProv` int(11) NOT NULL AUTO_INCREMENT,
  `F_Origen` int(11) DEFAULT 1,
  `F_Costo` float DEFAULT 0,
  PRIMARY KEY (`F_IdProdProv`) USING BTREE,
  KEY `tb_prodprov_fk1` (`F_ClaProve`) USING BTREE,
  CONSTRAINT `tb_prodprov2017_ibfk_1` FOREIGN KEY (`F_ClaProve`) REFERENCES `tb_proveedor` (`F_ClaProve`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

CREATE TABLE IF NOT EXISTS `tb_pzcaja` (
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  `F_ClaProvee` int(11) NOT NULL,
  `F_ClaMar` int(11) NOT NULL,
  `F_PzsCaja` int(11) NOT NULL,
  `F_ClaPro` varchar(20) NOT NULL,
  `F_ClaProSS` varchar(50) NOT NULL,
  PRIMARY KEY (`F_Id`) USING BTREE,
  KEY `pzscaja_fk1` (`F_ClaMar`) USING BTREE,
  CONSTRAINT `tb_pzcaja_ibfk_1` FOREIGN KEY (`F_ClaMar`) REFERENCES `tb_marca` (`F_ClaMar`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

CREATE TABLE IF NOT EXISTS `tb_pzxcaja` (
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  `F_ClaPro` varchar(20) NOT NULL,
  `F_Pzs` int(11) NOT NULL,
  PRIMARY KEY (`F_Id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

CREATE TABLE IF NOT EXISTS `tb_redfriaimp` (
  `F_DesUniIS` varchar(100) NOT NULL,
  `F_DesJurIS` varchar(100) NOT NULL,
  `F_ClaDoc` varchar(30) NOT NULL,
  `F_ClaPro` varchar(30) NOT NULL,
  `F_ClaLot` varchar(40) NOT NULL,
  `Caducidad` varchar(12) NOT NULL,
  `CantSur` varchar(10) NOT NULL,
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_Id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_ubicadevfactura` (
  `id` int(1) NOT NULL AUTO_INCREMENT,
  `F_ClaUbi` varchar(40) NOT NULL,
  `estatus` int(1) NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `F_ClaUbi` (`F_ClaUbi`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_ubicanomostrar` (
  `F_ClaUbi` text NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `tb_uniatnexclu` (
  `IdClaUni` int(4) NOT NULL AUTO_INCREMENT,
  `Clacli` varchar(10) NOT NULL,
  `NomClaCli` varchar(255) NOT NULL,
  `FechaSurtido` date DEFAULT NULL,
  `StsClaCli` int(2) NOT NULL,
  PRIMARY KEY (`IdClaUni`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `tb_unidis` (
  `F_ClaUniIS` varchar(20) NOT NULL,
  `F_DesUniIS` text NOT NULL,
  `F_ClaInt1` varchar(10) NOT NULL,
  `F_ClaInt2` varchar(10) NOT NULL,
  `F_ClaInt3` varchar(10) NOT NULL,
  `F_ClaInt4` varchar(10) NOT NULL,
  `F_ClaInt5` varchar(10) NOT NULL,
  `F_MedUniIS` varchar(20) NOT NULL,
  `F_LocUniIS` int(6) NOT NULL,
  `F_MunUniIS` int(5) NOT NULL,
  `F_JurUniIS` varchar(15) NOT NULL,
  `F_RegUniIS` int(2) NOT NULL,
  `F_NivUniIS` varchar(2) NOT NULL,
  `F_ClaInt6` varchar(10) NOT NULL,
  `F_ClaInt7` varchar(10) NOT NULL,
  `F_ClaInt8` varchar(10) NOT NULL,
  `F_ClaInt9` varchar(10) NOT NULL,
  `F_ClaInt10` varchar(10) NOT NULL,
  `F_ClaLugEnt` varchar(20) NOT NULL,
  `F_CooUniIS` varchar(3) NOT NULL,
  `F_ClaSap` varchar(255) NOT NULL,
  `F_Id` int(11) NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`F_Id`) USING BTREE,
  KEY `FK_JuriIs` (`F_JurUniIS`) USING BTREE,
  KEY `FK_CorIS` (`F_CooUniIS`) USING BTREE,
  KEY `F_ClaUniIS` (`F_ClaUniIS`) USING BTREE,
  KEY `FK_MedCo` (`F_MedUniIS`) USING BTREE,
  KEY `FK_RegUni` (`F_RegUniIS`) USING BTREE,
  KEY `FK_MunUni` (`F_MunUniIS`) USING BTREE,
  KEY `FK_LocaUni` (`F_LocUniIS`) USING BTREE,
  KEY `nivel_id1` (`F_NivUniIS`,`F_ClaInt1`) USING BTREE,
  KEY `nivel_id5` (`F_NivUniIS`,`F_ClaInt5`) USING BTREE,
  KEY `nivel_id2` (`F_NivUniIS`,`F_ClaInt2`) USING BTREE,
  KEY `nivel_id3` (`F_NivUniIS`,`F_ClaInt3`) USING BTREE,
  KEY `nivel_id4` (`F_NivUniIS`,`F_ClaInt4`) USING BTREE,
  KEY `F_ClaInt1` (`F_ClaInt1`) USING BTREE,
  KEY `F_ClaInt2` (`F_ClaInt2`) USING BTREE,
  KEY `F_ClaInt3` (`F_ClaInt3`) USING BTREE,
  KEY `F_ClaInt4` (`F_ClaInt4`) USING BTREE,
  KEY `F_ClaInt5` (`F_ClaInt5`) USING BTREE,
  CONSTRAINT `FK_LocaUni` FOREIGN KEY (`F_LocUniIS`) REFERENCES `tb_locais` (`F_ClaLocIS`) ON UPDATE CASCADE,
  CONSTRAINT `FK_MunUni` FOREIGN KEY (`F_MunUniIS`) REFERENCES `tb_muniis` (`F_ClaMunIS`) ON UPDATE CASCADE,
  CONSTRAINT `FK_RegUni` FOREIGN KEY (`F_RegUniIS`) REFERENCES `tb_regiis` (`F_ClaRegIS`) ON UPDATE CASCADE,
  CONSTRAINT `tb_unidis_ibfk_1` FOREIGN KEY (`F_CooUniIS`) REFERENCES `tb_cooris` (`F_ClaCooIS`) ON UPDATE CASCADE,
  CONSTRAINT `tb_unidis_ibfk_2` FOREIGN KEY (`F_JurUniIS`) REFERENCES `tb_juriis` (`F_ClaJurIS`) ON UPDATE CASCADE,
  CONSTRAINT `tb_unidis_ibfk_4` FOREIGN KEY (`F_MedUniIS`) REFERENCES `tb_mediis` (`F_ClaMedIs`) ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `ubicaciones_excluidas` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `ubicacion` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

CREATE TABLE IF NOT EXISTS `usuarios` (
  `id_usu` int(11) NOT NULL AUTO_INCREMENT,
  `nombre` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `user` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `pass` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `rol` int(1) DEFAULT NULL,
  `baja` int(1) DEFAULT NULL,
  PRIMARY KEY (`id_usu`) USING BTREE,
  KEY `id_usu` (`id_usu`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci COMMENT='InnoDB free: 93184 kB; (`cla_uni`) REFER `receta_electronica';

CREATE TABLE IF NOT EXISTS `usuarios_reporteador` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `nombre_usuario` varchar(150) NOT NULL,
  `contrasena` varchar(255) NOT NULL,
  `nombre` varchar(150) NOT NULL,
  `apellido_paterno` varchar(200) NOT NULL,
  `apellido_materno` varchar(200) NOT NULL,
  `estatus` enum('ACTIVO','SUSPENDIDO','') NOT NULL,
  `proyecto_id` int(2) NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `fk_tb_proyectos_id` (`proyecto_id`) USING BTREE,
  CONSTRAINT `fk_tb_proyectos_id` FOREIGN KEY (`proyecto_id`) REFERENCES `tb_proyectos` (`F_Id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_general_ci;

-- Renglones de configuración que leía el código anterior (los mismos que tenía la base real).
INSERT IGNORE INTO tb_ubicadevfactura (id, F_ClaUbi, estatus) VALUES (1, 'UBICACION DE ORIGEN', 1), (2, 'INCIDENCIAS_REMISIONES', 1);
INSERT INTO ubicaciones_excluidas (ubicacion)
  SELECT 'NUEVA' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM ubicaciones_excluidas WHERE ubicacion = 'NUEVA');
INSERT INTO tb_ubicanomostrar (F_ClaUbi)
  SELECT '''CADUCADOS'',''MERMA'', ''CROSSDOCKMORELIA'', ''INGRESOS_V'', ''AT'' ,''A0T'',''AT2'',  ''AT3'', ''AT4'', ''ATI'',''NUEVA'', ''NUEVAT'',''duplicado'',''CADUCADOSFARMACIA'',''CADUCADOS_CONTROLADO'',''CADUCADOS AT''' FROM DUAL
   WHERE NOT EXISTS (SELECT 1 FROM tb_ubicanomostrar);

-- 3. Vistas como estaban ----------------------------------------------------------------------------------
CREATE OR REPLACE ALGORITHM=UNDEFINED SQL SECURITY DEFINER VIEW vw_apartado AS
SELECT tb_apartado.F_IdLote AS F_IdLote, SUM(tb_apartado.F_Cant) AS apartado
  FROM tb_apartado WHERE tb_apartado.F_Status = 1 GROUP BY tb_apartado.F_IdLote;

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
   AND f.F_ClaPro NOT IN (SELECT tb_claves_excluidas.F_ClaPro FROM tb_claves_excluidas)
 GROUP BY f.F_ClaCli, f.F_ClaPro, f.F_FecEnt, f.F_ClaDoc, l.F_Proyecto, f.F_Lote, l.F_Origen
 ORDER BY f.F_FecEnt, f.F_ClaDoc, f.F_ClaPro;

-- 4. Cierres manuales de OC: de tb_pedido_sialss a estatus_compras, y fuera las columnas -------------------
SET @hay := (SELECT COUNT(*) FROM information_schema.COLUMNS
              WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_pedido_sialss' AND COLUMN_NAME = 'F_Cerrada');
SET @sql := IF(@hay > 0,
  'INSERT INTO estatus_compras (no_orden_compra, estatus, fecha_cerrado, usuario_cierre)
   SELECT p.F_NoCompra, ''CERRADO'', DATE(MAX(p.F_FecCierre)), IFNULL(MAX(p.F_UsuCierre), 0)
     FROM tb_pedido_sialss p
    WHERE p.F_Cerrada = 1
      AND NOT EXISTS (SELECT 1 FROM estatus_compras e WHERE e.no_orden_compra = p.F_NoCompra AND e.estatus = ''CERRADO'')
    GROUP BY p.F_NoCompra',
  'DO 0');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

ALTER TABLE tb_pedido_sialss
  DROP COLUMN IF EXISTS F_Cerrada,
  DROP COLUMN IF EXISTS F_UsuCierre,
  DROP COLUMN IF EXISTS F_FecCierre;

SET FOREIGN_KEY_CHECKS = @fk_previo;

-- Comprobación: deben salir 27 (25 tablas + 2 vistas), 1 en tb_abastoweb y 0 columnas de cierre.
SELECT
  (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN
    ('estatus_compras','tb_apartado','tb_cargacaducos','tb_cargainventario','tb_cargaocisem','tb_cargareqcompra',
     'tb_cbmedica','tb_claves_excluidas','tb_cooris','tb_imprepcon','tb_imprepreq','tb_locais','tb_mediis',
     'tb_prodprov','tb_prodprov2017','tb_pzcaja','tb_pzxcaja','tb_redfriaimp','tb_ubicadevfactura',
     'tb_ubicanomostrar','tb_uniatnexclu','tb_unidis','ubicaciones_excluidas','usuarios','usuarios_reporteador',
     'vw_apartado','v_facturacion')) AS recreadas,
  (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_abastoweb') AS tb_abastoweb,
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_pedido_sialss'
      AND COLUMN_NAME IN ('F_Cerrada','F_UsuCierre','F_FecCierre')) AS columnas_cierre_oc;
