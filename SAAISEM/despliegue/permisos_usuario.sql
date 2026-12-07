-- Permisos especiales por usuario en la base, en lugar de listas de usuarios escritas en el código (07/12/2026).
-- tb_permiso: catálogo de permisos. tb_permiso_usuario: qué usuario (F_Usu, el de la sesión) tiene cada permiso.
-- Lo lee mx.medalfa.sialss.config.PermisosUsuario. Carga los usuarios que estaban fijos en ReglasRedistribucion y en
-- hh/leerInsRedist.jsp, hh/leerInsRedistCBUbica.jsp y hh/ingCantRedist.jsp (no importa si el usuario ya no existe:
-- solo da permiso a quien entra con ese F_Usu).
-- Requiere permiso CREATE (correr con un usuario administrador). Repetible. Reversa: permisos_usuario_reversa.sql.
-- Para dar o quitar un permiso después:
--   INSERT INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta) VALUES ('<usuario>', 'REDIST_ACOPIO', '<quien>')
--     ON DUPLICATE KEY UPDATE F_Activo = 1;
--   UPDATE tb_permiso_usuario SET F_Activo = 0 WHERE F_Usu = '<usuario>' AND F_Permiso = 'REDIST_ACOPIO';
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS tb_permiso (
    F_Permiso     VARCHAR(40)  NOT NULL,
    F_Descripcion VARCHAR(200) NOT NULL,
    F_Activo      TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (F_Permiso)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS tb_permiso_usuario (
    F_Usu     VARCHAR(60) NOT NULL,
    F_Permiso VARCHAR(40) NOT NULL,
    F_Activo  TINYINT(1)  NOT NULL DEFAULT 1,
    F_UsuAlta VARCHAR(60) NOT NULL,
    F_FecAlta DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (F_Usu, F_Permiso),
    KEY idx_permiso_usuario_permiso (F_Permiso),
    CONSTRAINT fk_permiso_usuario_permiso FOREIGN KEY (F_Permiso) REFERENCES tb_permiso (F_Permiso)
) ENGINE = InnoDB;

INSERT INTO tb_permiso (F_Permiso, F_Descripcion) VALUES
    ('REDIST_ACOPIO', 'Redistribución: mover lo que está en ACOPIO o con origen 14'),
    ('REDIST_CONCILIACION', 'Redistribución: mover desde y hacia conciliación y las ubicaciones AT')
ON DUPLICATE KEY UPDATE F_Descripcion = VALUES(F_Descripcion);

INSERT IGNORE INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta)
SELECT u.F_Usu, 'REDIST_ACOPIO', 'permisos_usuario.sql'
  FROM (SELECT 'Aureliano' F_Usu UNION ALL SELECT 'AGomezFa' UNION ALL SELECT 'DcNJaen' UNION ALL SELECT 'ACruzMo'
        UNION ALL SELECT 'LMMarchan' UNION ALL SELECT 'JRobles' UNION ALL SELECT 'EDiazCe' UNION ALL SELECT 'MPadua'
        UNION ALL SELECT 'JEscutiaMu' UNION ALL SELECT 'DanielH' UNION ALL SELECT 'Ssaldana' UNION ALL SELECT 'maromero'
        UNION ALL SELECT 'SHernandezMi' UNION ALL SELECT 'GRamirezDi' UNION ALL SELECT 'LFuentesEs') u;

INSERT IGNORE INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta)
SELECT u.F_Usu, 'REDIST_CONCILIACION', 'permisos_usuario.sql'
  FROM (SELECT 'SHernandezMi' F_Usu UNION ALL SELECT 'GRamirezDi' UNION ALL SELECT 'LFuentesEs') u;

SELECT p.F_Permiso, COUNT(pu.F_Usu) usuarios, GROUP_CONCAT(pu.F_Usu ORDER BY pu.F_Usu) lista
  FROM tb_permiso p LEFT JOIN tb_permiso_usuario pu ON pu.F_Permiso = p.F_Permiso AND pu.F_Activo = 1
 GROUP BY p.F_Permiso;
