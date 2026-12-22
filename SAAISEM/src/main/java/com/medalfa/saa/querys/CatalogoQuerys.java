/*
 * Document   : CatalogoQuerys
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 22/12/2026
 */
package com.medalfa.saa.querys;

/**
 *
 * @author sistemas_cedis
 */
public class CatalogoQuerys {
    
    // Se obtiene la información de clave y descripción para autocomplete
    public static final String OBTENER_CLAVE_DESCRIPCION = "SELECT F_ClaPro AS clave, F_DesPro AS descripcion FROM tb_medica;";
    //public static final String OBTENER_CLAVE_DESCRIPCION = "SELECT F_ClaPro AS clave, REPLACE( REPLACE ( F_DesPro, '\\\\r', ''), '\\\\n', '' ) AS descripcion FROM tb_medica;";
    
    // Se obtiene encabezado con existencia por descripción y clave
    public static final String OBTENER_ENCABEZADO_DESCRIPCION = "SELECT l.F_ClaPro AS clave, m.F_DesPro AS descripcion, SUM(l.F_ExiLot) AS existencia FROM tb_lote l INNER JOIN tb_medica m ON m.F_DesPro = ? AND l.F_ClaPro = m.F_ClaPro AND l.F_ExiLot >= 0 GROUP BY l.F_ClaPro";
    //public static final String OBTENER_ENCABEZADO_CLAVE = "SELECT l.F_ClaPro AS clave, m.F_DesPro AS descripcion, SUM(l.F_ExiLot) AS existencia FROM tb_lote l INNER JOIN tb_medica m ON m.F_ClaPro = ? AND l.F_ClaPro = m.F_ClaPro AND l.F_ExiLot >= 0 GROUP BY l.F_ClaPro";
   public static final String OBTENER_ENCABEZADO_CLAVE = "SELECT m.F_ProMov AS clave,me.F_DesPro AS descripcion,  SUM(m.F_CantMov * m.F_SigMov) AS existencia FROM tb_movinv AS m INNER JOIN tb_medica me ON me.F_ClaPro = m.F_ProMov WHERE m.F_ProMov =  ?"  ; 
    // Se obtienen los lotes de la clave seleccionada
    public static final String OBTENER_LOTES_POR_CLAVE = "SELECT l.F_ClaLot AS lote, l.F_FecCad AS caducidad, l.F_Origen AS idOrigen, o.F_DesOri AS origen, l.F_FolLot AS idLote, IFNULL(GROUP_CONCAT(DISTINCT es.F_Estatus ORDER BY es.F_Estatus SEPARATOR ', '), '') AS estado FROM tb_lote l INNER JOIN tb_origen o ON l.F_ClaPro =? AND l.F_ClaLot <> 'X' AND l.F_Origen = o.F_ClaOri LEFT JOIN tb_estatus_lote es ON es.F_IdEstatus = l.F_IdEstatus GROUP BY l.F_ClaLot, l.F_FecCad, l.F_Origen;";
            
    // Obtener información por el FolLot
    public static final String OBTENER_INFORMACION_POR_FOLLOT="SELECT l.F_ClaPro AS clave, m.F_DesPro AS descripcion, l.F_FecCad AS caducidad, l.F_Origen AS idOrigen, o.F_DesOri AS descripcionOrigen, SUM( l.F_ExiLot) AS existencia, IFNULL(GROUP_CONCAT(DISTINCT p.F_DesProy ORDER BY p.F_DesProy SEPARATOR ', '), '') AS proyecto, IFNULL(GROUP_CONCAT(DISTINCT NULLIF(TRIM(l.F_tarima), '') ORDER BY l.F_tarima SEPARATOR ', '), '') AS tarima, IFNULL(GROUP_CONCAT(DISTINCT el.F_Estatus ORDER BY el.F_IdEstatus SEPARATOR ', '), '') AS estatus FROM tb_lote l INNER JOIN tb_origen o ON l.F_FolLot = ? INNER JOIN tb_medica m on m.F_ClaPro = l.F_ClaPro AND l.F_Origen = o.F_ClaOri LEFT JOIN tb_proyectos p ON p.F_Id = l.F_Proyecto LEFT JOIN tb_estatus_lote el ON el.F_IdEstatus = l.F_IdEstatus";
    public static final String OBTENER_INFORMACION_POR_LOTE_CADUCIDAD="SELECT l.F_ClaPro AS clave, m.F_DesPro AS descripcion, l.F_FecCad AS caducidad, l.F_Origen AS idOrigen, o.F_DesOri AS descripcionOrigen, SUM( l.F_ExiLot) AS existencia FROM tb_lote l INNER JOIN tb_origen o ON l.F_ClaPro = ? AND l.F_ClaLot = ? AND l.F_FecCad = ? AND l.F_Origen = ? AND l.F_Origen = o.F_ClaOri INNER JOIN tb_medica m ON m.F_ClaPro = l.F_ClaPro GROUP BY l.F_ClaPro, l.F_ClaLot, l.F_FecCad, l.F_Origen";
    
    public static final String OBTENER_ENCABEZADO_CLAVE_FECHAS = "SELECT L.F_ClaPro, M.F_DesPro, Mov.CantMov FROM tb_lote L INNER JOIN tb_medica M ON L.F_ClaPro = M.F_ClaPro INNER JOIN( SELECT F_ProMov, SUM(F_CantMov * F_SigMov) AS CantMov FROM tb_movinv M WHERE M.F_ProMov = ? AND M.F_ConMov != 1000 AND M.F_FecMov <= ? GROUP BY F_ProMov HAVING CantMov > 0) Mov ON L.F_ClaPro = Mov.F_ProMov WHERE l.F_ClaPro=?  GROUP BY L.F_ClaPro";
    public static final String OBTENER_ENCABEZADO_CLAVE_LOTE_CADUCIDAD_FECHAS = "SELECT SUM(m.F_CantMov * m.F_SigMov) AS existencia FROM tb_movinv m INNER JOIN( SELECT F_FolLot FROM tb_lote WHERE F_ClaPro = ? AND F_ClaLot = ? AND F_FecCad = ? AND F_Origen = ? GROUP BY F_FolLot) lote ON m.F_ProMov = ? AND M.F_ConMov != 1000 AND M.F_FecMov <= ? AND lote.F_FolLot = m.F_LotMov;";

    //Obtener Informacionv cliente

}
