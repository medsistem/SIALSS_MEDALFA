-- Migración de las contraseñas de MD5 (sin sal, débil) a PBKDF2-HMAC-SHA256 con sal (el mismo cifrado del PIN).
--
-- La migración la hace el propio sistema, sin interrumpir: cada usuario que inicia sesión con su contraseña actual
-- (todavía en MD5) hace que el login la vuelva a guardar cifrada en PBKDF2. No hay que pedir a nadie que la cambie.
-- Este script solo prepara la columna para que el hash nuevo (más largo que el MD5 de 32 caracteres) quepa.
--
-- IMPORTANTE: ejecutar ANTES de desplegar la versión nueva. Si la columna se queda en VARCHAR(80), el hash PBKDF2
-- (unos 80 caracteres) podría truncarse al guardarse y el usuario no podría volver a entrar.
USE `sialss_mdf`;

ALTER TABLE tb_usuario       MODIFY F_Pass VARCHAR(100) NOT NULL;
ALTER TABLE tb_usuariocompra MODIFY F_Pass VARCHAR(100) NOT NULL;

-- Comprobar el tipo:
SELECT table_name, column_type
  FROM information_schema.columns
 WHERE table_schema = 'sialss_mdf' AND column_name = 'F_Pass'
   AND table_name IN ('tb_usuario', 'tb_usuariocompra');

-- Cómo va la migración (cuántas contraseñas ya pasaron a PBKDF2 y cuántas siguen en MD5):
SELECT 'tb_usuario' AS tabla,
       SUM(F_Pass LIKE 'pbkdf2$%') AS pbkdf2,
       SUM(F_Pass REGEXP '^[0-9a-f]{32}$') AS md5,
       COUNT(*) AS total
  FROM tb_usuario
UNION ALL
SELECT 'tb_usuariocompra',
       SUM(F_Pass LIKE 'pbkdf2$%'),
       SUM(F_Pass REGEXP '^[0-9a-f]{32}$'),
       COUNT(*)
  FROM tb_usuariocompra;

-- Reversa de la columna (no revierte las contraseñas ya migradas; esas quedan en PBKDF2 y el sistema las sigue
-- aceptando): ALTER TABLE tb_usuario MODIFY F_Pass VARCHAR(80); ALTER TABLE tb_usuariocompra MODIFY F_Pass VARCHAR(80);
