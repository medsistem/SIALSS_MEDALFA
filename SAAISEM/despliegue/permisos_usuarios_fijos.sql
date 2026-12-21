-- Permisos que estaban como listas de usuarios escritas en el código (21/12/2026). Autor: sistemas_cedis.
-- Requiere permisos_usuario.sql (tablas tb_permiso y tb_permiso_usuario). Solo INSERT: no necesita CREATE. Repetible.
-- Reversa: permisos_usuarios_fijos_reversa.sql. Se corre ANTES de instalar el WAR: sin estos renglones, esos usuarios
-- pierden lo que tenían.
-- Carga los mismos usuarios que tenía el código (no importa si ya no existen: solo da permiso a quien entra con ese F_Usu).
-- En Devoluciones las dos listas del código diferían en MariaC y MCarmen; aquí van los dos.
-- Para dar o quitar un permiso después:
--   INSERT INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta) VALUES ('<usuario>', '<permiso>', '<quien>')
--     ON DUPLICATE KEY UPDATE F_Activo = 1;
--   UPDATE tb_permiso_usuario SET F_Activo = 0 WHERE F_Usu = '<usuario>' AND F_Permiso = '<permiso>';
SET NAMES utf8mb4;

INSERT INTO tb_permiso (F_Permiso, F_Descripcion) VALUES
    ('DEVO_CANCELACION', 'Devoluciones: registrar como concepto 4 (cancelación por salida) y no 5'),
    ('MODFOLIO_CANCELACION', 'Modificar Folio: registrar como concepto 4 (cancelación por salida) y no 5'),
    ('DEVO_FACTURAS', 'Devoluciones de facturas: entrar sin ser perfil 1'),
    ('DEVOLUCION_GLOBAL', 'Reimpresión de remisiones: botón de devolución global'),
    ('OC_ABRIR_CLAVE', 'Órdenes de compra: abrir una clave ya recibida (además del perfil 11)'),
    ('UBICA_CONSULTA_CH', 'Ubicaciones › Consultas (perfil 3): búsquedas que incluyen las ubicaciones CH')
ON DUPLICATE KEY UPDATE F_Descripcion = VALUES(F_Descripcion);

INSERT IGNORE INTO tb_permiso_usuario (F_Usu, F_Permiso, F_UsuAlta)
SELECT u.F_Usu, u.F_Permiso, 'permisos_usuarios_fijos.sql'
  FROM (SELECT 'Francisco' F_Usu, 'DEVO_CANCELACION' F_Permiso UNION ALL SELECT 'carolina', 'DEVO_CANCELACION'
        UNION ALL SELECT 'MariaC', 'DEVO_CANCELACION' UNION ALL SELECT 'MCarmen', 'DEVO_CANCELACION'
        UNION ALL SELECT 'GenaroC', 'DEVO_CANCELACION' UNION ALL SELECT 'HeidiA', 'DEVO_CANCELACION'
        -- ModificarFolio/ConsultaModificafolioDaoImpl
        UNION ALL SELECT 'Francisco', 'MODFOLIO_CANCELACION' UNION ALL SELECT 'carolina', 'MODFOLIO_CANCELACION'
        UNION ALL SELECT 'LuisJ', 'MODFOLIO_CANCELACION' UNION ALL SELECT 'MariaC', 'MODFOLIO_CANCELACION'
        UNION ALL SELECT 'GenaroC', 'MODFOLIO_CANCELACION'
        -- devolucionesFacturas.jsp
        UNION ALL SELECT 'Francisco', 'DEVO_FACTURAS' UNION ALL SELECT 'carolina', 'DEVO_FACTURAS'
        UNION ALL SELECT 'LuisJ', 'DEVO_FACTURAS' UNION ALL SELECT 'MariaC', 'DEVO_FACTURAS'
        UNION ALL SELECT 'GenaroC', 'DEVO_FACTURAS'
        -- reimp_factura.jsp
        UNION ALL SELECT 'ricardo', 'DEVOLUCION_GLOBAL' UNION ALL SELECT 'Francisco', 'DEVOLUCION_GLOBAL'
        UNION ALL SELECT 'sistemas', 'DEVOLUCION_GLOBAL' UNION ALL SELECT 'marlene', 'DEVOLUCION_GLOBAL'
        -- ordenesCompra.jsp
        UNION ALL SELECT 'sistemas', 'OC_ABRIR_CLAVE' UNION ALL SELECT 'dotor', 'OC_ABRIR_CLAVE'
        UNION ALL SELECT 'ricardoa', 'OC_ABRIR_CLAVE' UNION ALL SELECT 'DanielH', 'OC_ABRIR_CLAVE'
        -- Ubicaciones/Consultas.jsp
        UNION ALL SELECT 'Ana', 'UBICA_CONSULTA_CH' UNION ALL SELECT 'salvador', 'UBICA_CONSULTA_CH') u;

SELECT p.F_Permiso, COUNT(pu.F_Usu) usuarios, GROUP_CONCAT(pu.F_Usu ORDER BY pu.F_Usu) lista
  FROM tb_permiso p LEFT JOIN tb_permiso_usuario pu ON pu.F_Permiso = p.F_Permiso AND pu.F_Activo = 1
 WHERE p.F_Permiso IN ('DEVO_CANCELACION', 'MODFOLIO_CANCELACION', 'DEVO_FACTURAS', 'DEVOLUCION_GLOBAL',
                       'OC_ABRIR_CLAVE', 'UBICA_CONSULTA_CH')
 GROUP BY p.F_Permiso;
