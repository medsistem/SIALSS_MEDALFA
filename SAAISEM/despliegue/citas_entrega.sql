-- Agenda de citas de entrega de proveedores (menú ENTRADA › Agenda de Citas de Proveedores).
-- Crea:
--   tb_cita_vehiculo  catálogo de vehículos con el tiempo estimado de descarga (editable) y hasta cuántas piezas
--                     se sugiere cada uno.
--   tb_cita_inhabil   días inhábiles adicionales a sábados, domingos y feriados oficiales (esos los calcula el sistema).
--   tb_cita_entrega   una cita por entrega de una orden de compra (tb_pedido_sialss.F_NoCompra).
-- Y da de alta la opción del menú si el sistema usa las tablas de menú (tb_menu_opcion).
-- Es repetible. Requiere permiso CREATE (el usuario sialss_mdf no lo tiene: correrlo con un usuario administrador).
-- Reversa: citas_entrega_reversa.sql.
USE `sialss_mdf`;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_cita_vehiculo (
    F_IdVehiculo INT NOT NULL AUTO_INCREMENT,
    F_Nombre     VARCHAR(80) NOT NULL,
    F_Minutos    SMALLINT NOT NULL COMMENT 'Tiempo estimado de descarga en minutos (múltiplo de 30)',
    F_PiezasMax  INT NULL COMMENT 'Hasta cuántas piezas se sugiere este vehículo; NULL = sin límite',
    F_Orden      TINYINT NOT NULL DEFAULT 0,
    F_Status     CHAR(1) NOT NULL DEFAULT 'A' COMMENT 'A activo, B baja',
    PRIMARY KEY (F_IdVehiculo),
    UNIQUE KEY uk_cita_vehiculo_nombre (F_Nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
  COMMENT='Vehículos de entrega y tiempo estimado de descarga (Agenda de citas)';

INSERT IGNORE INTO tb_cita_vehiculo (F_Nombre, F_Minutos, F_PiezasMax, F_Orden) VALUES
    ('Camioneta de hasta 1 tonelada', 30, 1500, 1),
    ('Camioneta de 3.5 toneladas', 60, 5000, 2),
    ('Camión rabón o tórton', 90, 15000, 3),
    ('Tráiler', 120, NULL, 4);

CREATE TABLE IF NOT EXISTS tb_cita_inhabil (
    F_Fecha       DATE NOT NULL,
    F_Descripcion VARCHAR(120) NOT NULL,
    F_IdUsu       INT NOT NULL,
    F_FecCaptura  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (F_Fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
  COMMENT='Días sin recepción además de fines de semana y feriados oficiales (Agenda de citas)';

CREATE TABLE IF NOT EXISTS tb_cita_entrega (
    F_IdCita        INT NOT NULL AUTO_INCREMENT,
    F_NoCompra      VARCHAR(50) NOT NULL COMMENT 'tb_pedido_sialss.F_NoCompra',
    F_Proyecto      INT NOT NULL,
    F_Provee        VARCHAR(200) NOT NULL COMMENT 'tb_pedido_sialss.F_Provee (tb_proveedor.F_ClaProve)',
    F_NumEntrega    TINYINT NOT NULL COMMENT 'Número de entrega de la OC (1 a F_Priori)',
    F_Fecha         DATE NOT NULL,
    F_HoraIni       TIME NOT NULL,
    F_HoraFin       TIME NOT NULL,
    F_IdVehiculo    INT NOT NULL,
    F_Minutos       SMALLINT NOT NULL,
    F_Piezas        INT NOT NULL DEFAULT 0 COMMENT 'Piezas estimadas de la entrega',
    F_Traslape      TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1 = quien agendó aceptó que se cruce con otra cita',
    F_Obs           VARCHAR(300) NOT NULL DEFAULT '',
    F_Status        CHAR(1) NOT NULL DEFAULT 'A' COMMENT 'A agendada, C cancelada',
    F_IdUsu         INT NOT NULL COMMENT 'tb_usuarios.F_IdUsu de quien agendó o reprogramó',
    F_FecCaptura    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    F_FecModifica   DATETIME NULL,
    F_IdUsuCancela  INT NULL,
    F_FecCancela    DATETIME NULL,
    F_MotivoCancela VARCHAR(300) NULL,
    PRIMARY KEY (F_IdCita),
    KEY ix_cita_fecha (F_Fecha, F_Status),
    KEY ix_cita_oc (F_NoCompra, F_Status),
    CONSTRAINT fk_cita_vehiculo FOREIGN KEY (F_IdVehiculo) REFERENCES tb_cita_vehiculo (F_IdVehiculo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
  COMMENT='Citas de entrega de proveedores por orden de compra';

-- Menú (solo si el sistema usa las tablas de menú; si no, sale de menu-roles.csv, que ya trae la opción).
-- Perfiles: los mismos de Cerrar OC Manual (100, 1, 2, 3, 5, 6).
SET @hayMenu = (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tb_menu_opcion');
SET @sql = IF(@hayMenu = 0, 'DO 0',
    "INSERT INTO tb_menu_opcion (F_Acceso, F_Modulo, F_Opcion, F_Url, F_Ventana)
     VALUES ('ALMACEN', 'ENTRADA', 'Agenda de Citas de Proveedores', 'CitasEntrega.jsp', 0)
     ON DUPLICATE KEY UPDATE F_Modulo = VALUES(F_Modulo)");
PREPARE p FROM @sql; EXECUTE p; DEALLOCATE PREPARE p;
SET @sql = IF(@hayMenu = 0, 'DO 0',
    "INSERT IGNORE INTO tb_menu_perfil (F_IdOpcion, F_TipUsu)
     SELECT m.F_IdOpcion, t.F_IdTipo FROM tb_menu_opcion m
       JOIN tb_tipusuario t ON t.F_IdTipo IN ('100', '1', '2', '3', '5', '6')
      WHERE m.F_Acceso = 'ALMACEN' AND m.F_Url = 'CitasEntrega.jsp'");
PREPARE p FROM @sql; EXECUTE p; DEALLOCATE PREPARE p;

-- Comprobación
SELECT F_IdVehiculo, F_Nombre, F_Minutos, F_PiezasMax FROM tb_cita_vehiculo ORDER BY F_Orden;
SELECT TABLE_NAME, TABLE_ROWS FROM information_schema.TABLES
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ('tb_cita_vehiculo', 'tb_cita_inhabil', 'tb_cita_entrega');
