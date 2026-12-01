/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.medalfa.saa.querys;

/**
 *
 * @author IngMa
 */
public class OrdenesCompraQuerys 
{
    /* El cierre manual de una OC se guarda en tb_pedido_sialss (F_Cerrada, F_UsuCierre, F_FecCierre);
       antes se guardaba en la tabla estatus_compras, que se eliminó (despliegue/tablas_borrar.sql). */
    public static final String OBTENER_ORDENES_COMPRA = "SELECT pi.F_NoCompra FROM tb_pedido_sialss pi WHERE pi.F_Proyecto in(1) AND pi.F_Cerrada = 0 GROUP BY pi.F_NoCompra";
    public static final String OBTENER_PROVEEDORES_PEDIDOS = "SELECT pi.F_Provee, p.F_NomPro FROM tb_pedido_sialss pi INNER JOIN tb_proveedor p ON pi.F_Provee = p.F_ClaProve WHERE pi.F_Proyecto in(1) AND pi.F_Cerrada = 0 GROUP BY pi.F_Provee";
    public static final String OBTENER_POR_PROVEEDOR = "SELECT pi.F_NoCompra, pi.F_FecSur, p.F_NomPro FROM tb_pedido_sialss pi INNER JOIN tb_proveedor p ON p.F_ClaProve = pi.F_Provee WHERE pi.F_Provee = ? AND pi.F_Proyecto in(1) AND pi.F_Cerrada = 0 GROUP BY pi.F_NoCompra ORDER BY pi.F_FecSur";
    public static final String OBTENER_POR_NO_ORDEN = "SELECT pi.F_NoCompra, pi.F_FecSur, p.F_NomPro FROM tb_pedido_sialss pi INNER JOIN tb_proveedor p ON p.F_ClaProve = pi.F_Provee WHERE pi.F_NoCompra = ? AND pi.F_Proyecto in(1) GROUP BY pi.F_NoCompra ORDER BY pi.F_FecSur";
    /** Parámetros: 1 = id del usuario que cierra (tb_usuarios.F_IdUsu), 2 = número de OC. */
    public static final String INSERT_ESTATUS_ORDEN = "UPDATE tb_pedido_sialss SET F_Cerrada = 1, F_UsuCierre = ?, F_FecCierre = NOW() WHERE F_NoCompra = ?";
    public static final String OBTENER_REPORTE_ORDEN_CERRADAS = "SELECT pi.F_NoCompra AS noOrden, MAX(pi.F_FecCierre) AS fechaCerrado, IFNULL(MAX(CONCAT(u.F_Nombre, ' ', u.F_Apellido, ' ', u.F_ApellidoM)), '') AS usuario FROM tb_pedido_sialss pi LEFT JOIN tb_usuarios u ON u.F_IdUsu = pi.F_UsuCierre WHERE pi.F_Cerrada = 1 AND pi.F_NoCompra <> '-' GROUP BY pi.F_NoCompra";
}
